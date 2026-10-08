// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.transport.CatalogItemPipeState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.NativeTransportRuntime;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.AttachmentResourceIds;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

class CatalogItemPipeRuntimeTest {

    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final BooleanSupplier NEVER_UNAVAILABLE = () -> false;
    private static final Runnable NO_CHANGE = () -> { };

    private static TransportCatalogEntry itemPipe(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow();
    }

    private static SideAttachmentComponent attachments(Runnable changed) {
        return new SideAttachmentComponent(Gt6Attachments.REGISTRY, changed);
    }

    private static SideAttachmentComponent attachments() {
        return attachments(NO_CHANGE);
    }

    private static CatalogItemPipeRuntime runtime(TransportCatalogEntry entry) {
        return new CatalogItemPipeRuntime(entry, attachments(), NO_CHANGE, NEVER_UNAVAILABLE);
    }

    private static CatalogItemPipeRuntime runtime(int legacyId) {
        return runtime(itemPipe(legacyId));
    }

    private static ItemStack namedGold(String name) {
        ItemStack stack = new ItemStack(Items.GOLD_INGOT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static CatalogItemPipeState.Snapshot snapshot(CatalogItemPipeRuntime runtime) {
        return runtime.state().snapshot();
    }

    // 1. Known source constants
    @Test
    void knownItemPipeCapacitiesAndCatalogMaximum() {
        assertEquals(1, itemPipe(25002).capacity());
        assertEquals(2, itemPipe(25003).capacity());
        assertEquals(4, itemPipe(25004).capacity());

        long maximum = 0;
        for (TransportCatalogEntry entry
            : CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE)) {
            assertTrue(entry.capacity() > 0, entry.id() + " capacity");
            maximum = Math.max(maximum, entry.capacity());
        }
        assertEquals(2048, maximum);

        assertEquals(1, runtime(25002).slots());
        assertEquals(2, runtime(25003).slots());
        assertEquals(4, runtime(25004).slots());
    }

    // 2. Same-source multi-slot
    @Test
    void sameSourceMultiSlotAdmission() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        IItemHandler north = runtime.itemHandler(Direction.NORTH);
        IItemHandler east = runtime.itemHandler(Direction.EAST);

        assertTrue(north.insertItem(0, new ItemStack(Items.COPPER_INGOT, 4), false).isEmpty());
        assertEquals(4, runtime.stackInSlot(0).getCount());

        assertEquals(4, north.insertItem(0, new ItemStack(Items.COPPER_INGOT, 4), false).getCount());
        assertEquals(4, runtime.stackInSlot(0).getCount());

        assertEquals(4, east.insertItem(1, new ItemStack(Items.COPPER_INGOT, 4), false).getCount());
        assertTrue(runtime.stackInSlot(1).isEmpty());

        assertTrue(north.insertItem(1, new ItemStack(Items.COPPER_INGOT, 4), false).isEmpty());
        assertEquals(4, runtime.stackInSlot(1).getCount());

        CatalogItemPipeState.Snapshot before = snapshot(runtime);
        north.insertItem(0, new ItemStack(Items.COPPER_INGOT, 4), true);
        north.insertItem(1, new ItemStack(Items.COPPER_INGOT, 4), false);
        east.insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false);
        assertEquals(before, snapshot(runtime));
    }

    // 3. Simulation
    @Test
    void simulationCountsForSideAndContextFreeHandlers() {
        CatalogItemPipeRuntime sideRuntime = runtime(25003);
        IItemHandler side = sideRuntime.itemHandler(Direction.NORTH);
        assertEquals(6, side.insertItem(0, new ItemStack(Items.IRON_INGOT, 70), true).getCount());

        CatalogItemPipeRuntime nullRuntime = runtime(25003);
        IItemHandler contextFree = nullRuntime.itemHandler(null);
        assertEquals(1, contextFree.insertItem(0, new ItemStack(Items.IRON_SWORD, 2), true).getCount());

        assertTrue(sideRuntime.isEmpty());
        assertTrue(sideRuntime.stackInSlot(0).isEmpty());
        assertNull(sideRuntime.state().receivedFrom());
        assertTrue(nullRuntime.isEmpty());
        assertNull(nullRuntime.state().receivedFrom());
    }

    @Test
    void simulationLeavesCallbackCountStateAndStacksUnchanged() {
        AtomicInteger callbacks = new AtomicInteger();
        CatalogItemPipeRuntime runtime = new CatalogItemPipeRuntime(
            itemPipe(25003), attachments(callbacks::incrementAndGet),
            callbacks::incrementAndGet, NEVER_UNAVAILABLE);
        IItemHandler handler = runtime.itemHandler(Direction.NORTH);

        int before = callbacks.get();
        CatalogItemPipeState.Snapshot snapshot = snapshot(runtime);
        assertEquals(6, handler.insertItem(0, new ItemStack(Items.IRON_INGOT, 70), true).getCount());
        assertEquals(before, callbacks.get());
        assertEquals(snapshot, snapshot(runtime));
        assertTrue(runtime.isEmpty());
        assertNull(runtime.state().receivedFrom());
    }

    @Test
    void executeMatchesSimulatedCountAndRemainder() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        IItemHandler handler = runtime.itemHandler(Direction.NORTH);

        ItemStack offered = new ItemStack(Items.IRON_INGOT, 70);
        int simulatedRemainder = handler.insertItem(0, offered, true).getCount();
        int executedRemainder = handler.insertItem(0, offered, false).getCount();

        assertEquals(simulatedRemainder, executedRemainder);
        assertEquals(offered.getCount() - executedRemainder, runtime.stackInSlot(0).getCount());
    }

    // 4. All six faces and copy semantics
    @Test
    void allSixFacesPreserveFullComponentIdentity() {
        for (Direction side : Direction.values()) {
            CatalogItemPipeRuntime runtime = runtime(25003);
            IItemHandler handler = runtime.itemHandler(side);

            ItemStack named = namedGold("AdapterTest");
            assertTrue(handler.insertItem(0, named, false).isEmpty());

            ItemStack extracted = handler.extractItem(0, 64, false);
            assertTrue(ItemStack.isSameItemSameComponents(named, extracted));
            assertEquals(named.getCount(), extracted.getCount());
            assertEquals("AdapterTest", extracted.get(DataComponents.CUSTOM_NAME).getString());
        }
    }

    @Test
    void returnedStacksAreCopies() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        IItemHandler handler = runtime.itemHandler(Direction.NORTH);
        assertTrue(handler.insertItem(0, new ItemStack(Items.IRON_INGOT, 5), false).isEmpty());

        IItemHandler contextFree = runtime.itemHandler(null);
        ItemStack viaHandler = handler.getStackInSlot(0);
        viaHandler.setCount(1);
        assertEquals(5, runtime.stackInSlot(0).getCount());

        ItemStack viaContextFree = contextFree.getStackInSlot(0);
        viaContextFree.setCount(1);
        assertEquals(5, runtime.stackInSlot(0).getCount());

        ItemStack viaRuntime = runtime.stackInSlot(0);
        viaRuntime.setCount(1);
        assertEquals(5, runtime.stackInSlot(0).getCount());
    }

    // 5. Filter and controller
    @Test
    void itemFilterAppliesPerResource() {
        SideAttachmentComponent comp = attachments();
        CatalogItemPipeRuntime runtime =
            new CatalogItemPipeRuntime(itemPipe(25003), comp, NO_CHANGE, NEVER_UNAVAILABLE);
        comp.install(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());

        IItemHandler north = runtime.itemHandler(Direction.NORTH);
        // Empty whitelist rejects everything.
        assertEquals(4, north.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).getCount());
        assertTrue(runtime.isEmpty());

        comp.interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.configure(AttachmentResourceIds.item(new ItemStack(Items.IRON_INGOT)),
                0, 0, false));

        assertTrue(north.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty());
        CatalogItemPipeState.Snapshot afterIron = snapshot(runtime);
        assertEquals(4, north.insertItem(1, new ItemStack(Items.GOLD_INGOT, 4), false).getCount());
        assertEquals(afterIron, snapshot(runtime));

        // Toggle to blacklist: use() flips the mode; iron then rejects, gold allows.
        comp.interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(0, 0, false));
        runtime.itemHandler(null).extractItem(0, 64, false);

        assertEquals(4, north.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).getCount());
        assertTrue(north.insertItem(0, new ItemStack(Items.GOLD_INGOT, 4), false).isEmpty());
    }

    @Test
    void coverControllerGatesFilteredFaces() {
        SideAttachmentComponent comp = attachments();
        CatalogItemPipeRuntime runtime =
            new CatalogItemPipeRuntime(itemPipe(25004), comp, NO_CHANGE, NEVER_UNAVAILABLE);
        comp.install(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        comp.interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.configure(AttachmentResourceIds.item(new ItemStack(Items.IRON_INGOT)),
                0, 0, false));
        comp.install(AttachmentSide.SOUTH, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());

        IItemHandler north = runtime.itemHandler(Direction.NORTH);
        assertTrue(north.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty());

        assertTrue(comp.refreshHostState(side -> 0));
        assertEquals(4, north.insertItem(1, new ItemStack(Items.IRON_INGOT, 4), false).getCount());
        assertTrue(north.extractItem(0, 4, false).isEmpty());

        assertTrue(comp.refreshHostState(side -> 15));
        assertEquals(4, north.extractItem(0, 4, false).getCount());
        assertTrue(runtime.stackInSlot(0).isEmpty());
    }

    // 6. True execute shortfall
    @Test
    void trueExecuteShortfallRollsRemainderIntoOriginalSlot() {
        CatalogItemPipeRuntime source = runtime(25003);
        IItemHandler contextFree = source.itemHandler(null);
        assertTrue(contextFree.insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false).isEmpty());
        assertTrue(contextFree.insertItem(1, new ItemStack(Items.GOLD_INGOT, 7), false).isEmpty());

        ItemStackHandler destination = new ItemStackHandler(1) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) {
                    return ItemStack.EMPTY;
                }
                int accepted = Math.min(4, stack.getCount());
                ItemStack toInsert = stack.copyWithCount(accepted);
                ItemStack superRemainder = super.insertItem(slot, toInsert, false);
                int stored = accepted - superRemainder.getCount();
                return stack.copyWithCount(stack.getCount() - stored);
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }
        };

        CatalogItemPipeRuntime outlet = runtime(25003);
        CatalogItemPipeState.Snapshot beforeState = snapshot(source);
        int moved = source.moveStackTo(0, outlet, Direction.EAST, destination);

        assertEquals(4, moved);
        assertEquals(4, destination.getStackInSlot(0).getCount());
        assertEquals(6, source.stackInSlot(0).getCount());
        assertEquals(7, source.stackInSlot(1).getCount());
        assertTrue(source.stackInSlot(1).is(Items.GOLD_INGOT));
        assertEquals(beforeState, snapshot(source));
        assertEquals(outlet.state().capacity(), outlet.state().remainingCapacity(0L));

        assertEquals(6, source.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 6), false).getCount());
    }

    // 7. Output gate independence
    @Test
    void outputMaskBlocksOnlyItsOwnFaceAndOutlet() {
        CatalogItemPipeRuntime source = runtime(25003);
        assertTrue(source.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 6), false).isEmpty());

        source.cycleSideConfiguration(Direction.NORTH);
        assertTrue(source.state().isOutputDisabled(AttachmentSide.NORTH));
        assertFalse(source.canOutput(Direction.NORTH, source.stackInSlot(0)));

        ItemStackHandler south = new ItemStackHandler(1);
        assertEquals(6, source.moveStackTo(0, runtime(25003), Direction.SOUTH, south));

        // Disabled EAST on source must not block when a distinct outlet EAST is open.
        CatalogItemPipeRuntime source2 = runtime(25003);
        assertTrue(source2.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty());
        source2.cycleSideConfiguration(Direction.EAST);
        assertTrue(source2.state().isOutputDisabled(AttachmentSide.EAST));

        CatalogItemPipeRuntime openOutlet = runtime(25003);
        ItemStackHandler east = new ItemStackHandler(1);
        assertEquals(3, source2.moveStackTo(0, openOutlet, Direction.EAST, east));
        assertEquals(3, east.getStackInSlot(0).getCount());

        // But an outlet with EAST output disabled does block its own face.
        CatalogItemPipeRuntime blockedOutlet = runtime(25003);
        blockedOutlet.cycleSideConfiguration(Direction.EAST);
        ItemStackHandler blocked = new ItemStackHandler(1);
        CatalogItemPipeRuntime source3 = runtime(25003);
        assertTrue(source3.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty());
        assertEquals(0, source3.moveStackTo(0, blockedOutlet, Direction.EAST, blocked));
        assertEquals(3, source3.stackInSlot(0).getCount());
        assertTrue(blocked.getStackInSlot(0).isEmpty());
    }

    @Test
    void sameRuntimeDoesNotReturnStackToItsOwningFaces() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        assertTrue(runtime.itemHandler(Direction.NORTH)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty());

        assertEquals(0, runtime.moveStackTo(0, runtime, Direction.NORTH, new ItemStackHandler(1)));
        assertEquals(2, runtime.stackInSlot(0).getCount());

        ItemStackHandler south = new ItemStackHandler(1);
        assertEquals(2, runtime.moveStackTo(0, runtime, Direction.SOUTH, south));
        assertEquals(2, south.getStackInSlot(0).getCount());
        assertTrue(runtime.stackInSlot(0).isEmpty());
    }

    @Test
    void disabledOutputAllowsExternalExtraction() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        assertTrue(runtime.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty());

        runtime.cycleSideConfiguration(Direction.NORTH);
        assertTrue(runtime.state().isOutputDisabled(AttachmentSide.NORTH));
        assertFalse(runtime.canOutput(Direction.NORTH, runtime.stackInSlot(0)));
        assertEquals(3, runtime.itemHandler(Direction.NORTH).extractItem(0, 64, false).getCount());
    }

    // 8. Full / incompatible destination
    @Test
    void fullOrIncompatibleDestinationLeavesStateUnchanged() {
        CatalogItemPipeRuntime source = runtime(25003);
        assertTrue(source.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty());

        CatalogItemPipeState.Snapshot beforeState = snapshot(source);

        ItemStackHandler full = new ItemStackHandler(1);
        full.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        assertEquals(0, source.moveStackTo(0, runtime(25003), Direction.EAST, full));

        assertEquals(4, source.stackInSlot(0).getCount());
        assertEquals(64, full.getStackInSlot(0).getCount());
        assertEquals(beforeState, snapshot(source));
        assertEquals(source.state().capacity(), source.state().remainingCapacity(0L));
    }

    // 9. Real old reserve independence
    @Test
    void oldCoreReserveIsIndependentFromRuntimeState() {
        TransportCatalogEntry pipe = itemPipe(25002);
        NativeTransportRuntime compat = new NativeTransportRuntime(pipe);
        assertEquals(1, compat.reserve(1, false).acceptedUnits());
        assertEquals(1, compat.usedUnitsThisTick());

        CatalogItemPipeRuntime runtime = runtime(pipe);
        assertTrue(runtime.itemHandler(null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty());
        assertEquals(1, runtime.state().remainingCapacity(0L));

        ItemStackHandler destination = new ItemStackHandler(1);
        assertEquals(1, runtime.moveStackTo(0, runtime(25002), Direction.NORTH, destination));
        assertTrue(runtime.recordTransfer(0L));
        assertEquals(0L, runtime.state().remainingCapacity(0L));
        assertEquals(1, compat.usedUnitsThisTick());

        compat.beginTick();
        assertEquals(0, compat.usedUnitsThisTick());
        assertEquals(0L, runtime.state().remainingCapacity(0L));
    }

    // 10. Retained handler rejects after removal
    @Test
    void retainedHandlerRejectsWhenUnavailable() {
        AtomicBoolean removed = new AtomicBoolean(false);
        CatalogItemPipeRuntime runtime = new CatalogItemPipeRuntime(
            itemPipe(25003), attachments(), NO_CHANGE, removed::get);
        IItemHandler handler = runtime.itemHandler(Direction.NORTH);

        assertTrue(handler.insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty());
        assertTrue(runtime.stackInSlot(0).is(Items.IRON_INGOT));
        assertEquals(2, runtime.stackInSlot(0).getCount());

        removed.set(true);
        assertEquals(1, handler.insertItem(1, new ItemStack(Items.IRON_INGOT, 1), false).getCount());
        assertTrue(handler.extractItem(0, 1, false).isEmpty());
        assertEquals(0, runtime.moveStackTo(0, runtime(25003), Direction.NORTH,
            new ItemStackHandler(1)));
        assertEquals(2, runtime.stackInSlot(0).getCount());
        assertTrue(runtime.stackInSlot(1).isEmpty());
    }

    // 11. Sparse save / load
    @Test
    void sparseSaveAndRestoreRoundTripsExactly() {
        CatalogItemPipeRuntime runtime = runtime(25004);
        runtime.cycleSideConfiguration(Direction.NORTH);
        runtime.cycleSideConfiguration(Direction.EAST);
        runtime.cycleSideConfiguration(Direction.EAST);

        IItemHandler up = runtime.itemHandler(Direction.UP);
        assertTrue(up.insertItem(3, namedGold("SparseNode"), false).isEmpty());
        assertTrue(runtime.recordTransfer(40L));

        CatalogItemPipeState.Snapshot before = snapshot(runtime);
        CompoundTag saved = runtime.save(REGISTRIES);

        CatalogItemPipeRuntime restored = runtime(25004);
        restored.load(saved, REGISTRIES);

        assertTrue(restored.stackInSlot(0).isEmpty());
        assertTrue(restored.stackInSlot(1).isEmpty());
        assertTrue(restored.stackInSlot(2).isEmpty());
        assertTrue(restored.stackInSlot(3).is(Items.GOLD_INGOT));
        assertEquals(1, restored.stackInSlot(3).getCount());
        assertEquals("SparseNode",
            restored.stackInSlot(3).get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(AttachmentSide.UP, restored.state().receivedFrom());
        assertEquals(before, snapshot(restored));
    }

    @Test
    void malformedAndFutureSavesRejectedAtomically() {
        CatalogItemPipeRuntime source = runtime(25004);
        assertTrue(source.itemHandler(Direction.UP)
            .insertItem(3, new ItemStack(Items.IRON_INGOT, 5), false).isEmpty());
        CompoundTag good = source.save(REGISTRIES);

        CatalogItemPipeRuntime target = runtime(25004);
        assertTrue(target.itemHandler(null)
            .insertItem(0, new ItemStack(Items.DIAMOND, 2), false).isEmpty());
        CatalogItemPipeState.Snapshot sentinelState = snapshot(target);
        CompoundTag sentinelTag = target.save(REGISTRIES);

        CompoundTag futureSchema = good.copy();
        futureSchema.putInt("schema_version", 2);
        assertRejectedAtomically(target, futureSchema, sentinelState, sentinelTag);

        CompoundTag wrongSize = good.copy();
        ItemStackHandler smaller = new ItemStackHandler(1);
        wrongSize.put("inventory", smaller.serializeNBT(REGISTRIES));
        assertRejectedAtomically(target, wrongSize, sentinelState, sentinelTag);

        CompoundTag duplicateSlot = good.copy();
        duplicateSlot.put("inventory", duplicateSlotInventory(REGISTRIES));
        assertRejectedAtomically(target, duplicateSlot, sentinelState, sentinelTag);

        CompoundTag outOfRange = good.copy();
        outOfRange.put("inventory", outOfRangeInventory(REGISTRIES));
        assertRejectedAtomically(target, outOfRange, sentinelState, sentinelTag);

        CompoundTag invalidSide = good.copy();
        invalidSide.putString("received_from", "NOT_A_SIDE");
        assertRejectedAtomically(target, invalidSide, sentinelState, sentinelTag);

        CompoundTag invalidMask = good.copy();
        invalidMask.putInt("disabled_inputs", Integer.MAX_VALUE);
        assertRejectedAtomically(target, invalidMask, sentinelState, sentinelTag);

        CompoundTag invalidCounter = good.copy();
        invalidCounter.putInt("transfers", -1);
        assertRejectedAtomically(target, invalidCounter, sentinelState, sentinelTag);
    }

    private static void assertRejectedAtomically(
        CatalogItemPipeRuntime target,
        CompoundTag bad,
        CatalogItemPipeState.Snapshot sentinelState,
        CompoundTag sentinelTag
    ) {
        assertThrows(IllegalArgumentException.class, () -> target.load(bad, REGISTRIES));
        assertEquals(sentinelState, snapshot(target));
        assertTrue(target.stackInSlot(0).is(Items.DIAMOND));
        assertEquals(2, target.stackInSlot(0).getCount());
        assertEquals(sentinelTag, target.save(REGISTRIES));
    }

    private static CompoundTag duplicateSlotInventory(HolderLookup.Provider registries) {
        CompoundTag inventory = serializedGoldInventory(registries);
        net.minecraft.nbt.ListTag items = inventory.getList("Items", Tag.TAG_COMPOUND);
        items.add(items.getCompound(0).copy());
        inventory.put("Items", items);
        return inventory;
    }

    private static CompoundTag outOfRangeInventory(HolderLookup.Provider registries) {
        CompoundTag inventory = serializedGoldInventory(registries);
        net.minecraft.nbt.ListTag items = inventory.getList("Items", Tag.TAG_COMPOUND);
        items.getCompound(0).putInt("Slot", 7);
        inventory.put("Items", items);
        return inventory;
    }

    private static CompoundTag serializedGoldInventory(HolderLookup.Provider registries) {
        ItemStackHandler handler = new ItemStackHandler(4);
        handler.setStackInSlot(3, new ItemStack(Items.GOLD_INGOT, 1));
        return handler.serializeNBT(registries);
    }

    // 12. Drain
    @Test
    void repeatedDrainReturnsContentExactlyOnce() {
        CatalogItemPipeRuntime runtime = runtime(25003);
        assertTrue(runtime.itemHandler(Direction.NORTH)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty());
        assertNotNull(runtime.state().receivedFrom());

        List<ItemStack> first = runtime.drainContents();
        assertEquals(1, first.size());
        assertEquals(3, first.get(0).getCount());
        assertTrue(first.get(0).is(Items.IRON_INGOT));
        assertTrue(runtime.isEmpty());
        assertNull(runtime.state().receivedFrom());
        assertNull(runtime.state().previousReceivedFrom());

        List<ItemStack> second = runtime.drainContents();
        assertTrue(second.isEmpty());
    }

}
