// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.junit.jupiter.api.Test;

/**
 * Focused contract tests for {@link CatalogChestRuntime}. Uses only builtin
 * items and pinned platform behavior; no registered GT6 content required.
 */
class CatalogChestRuntimeTest {

    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogChestRuntime runtime(AtomicInteger dirty) {
        return new CatalogChestRuntime(dirty::incrementAndGet, player -> true);
    }

    private static CatalogChestRuntime runtime() {
        return runtime(new AtomicInteger());
    }

    // --- size / index ----------------------------------------------------

    @Test
    void hasFiftyFourSlotsWithValidEndpoints() {
        CatalogChestRuntime runtime = runtime();
        assertEquals(54, runtime.getContainerSize());
        assertEquals(54, runtime.itemHandler().getSlots());
        assertEquals(ItemStack.EMPTY, runtime.getItem(0));
        assertEquals(ItemStack.EMPTY, runtime.getItem(53));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void illegalSlotCannotMutate() {
        CatalogChestRuntime runtime = runtime();
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.getItem(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.getItem(54));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.setItem(54, new ItemStack(Items.IRON_INGOT)));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.removeItem(-1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().getStackInSlot(54));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().getSlotLimit(54));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().isItemValid(54, new ItemStack(Items.IRON_INGOT)));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().insertItem(54, new ItemStack(Items.IRON_INGOT), false));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().insertItem(54, ItemStack.EMPTY, false));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().extractItem(54, 1, false));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.itemHandler().extractItem(54, 0, false));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void slotLimitIsSixtyFour() {
        CatalogChestRuntime runtime = runtime();
        assertEquals(64, runtime.getMaxStackSize());
        assertEquals(64, runtime.itemHandler().getSlotLimit(0));
        assertEquals(64, runtime.getMaxStackSize(new ItemStack(Items.IRON_INGOT)));
    }

    // --- stack limits ----------------------------------------------------

    @Test
    void ironDefaultLimitIsSixtyFour() {
        CatalogChestRuntime runtime = runtime();
        ItemStack remainder = runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);
        assertTrue(remainder.isEmpty());
        assertEquals(64, runtime.getItem(0).getCount());
    }

    @Test
    void enderPearlLimitIsSixteen() {
        CatalogChestRuntime runtime = runtime();
        ItemStack remainder = runtime.itemHandler().insertItem(0, new ItemStack(Items.ENDER_PEARL, 16), false);
        assertTrue(remainder.isEmpty());
        ItemStack overflow = runtime.itemHandler().insertItem(0, new ItemStack(Items.ENDER_PEARL, 1), false);
        assertEquals(1, overflow.getCount());
        assertEquals(16, runtime.getItem(0).getCount());
    }

    @Test
    void unstackableSwordLimitIsOne() {
        CatalogChestRuntime runtime = runtime();
        ItemStack remainder = runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_SWORD, 1), false);
        assertTrue(remainder.isEmpty());
        ItemStack overflow = runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_SWORD, 1), false);
        assertEquals(1, overflow.getCount());
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void dynamicMaxStackSizeNinetyNineIsClampedToSixtyFour() {
        CatalogChestRuntime runtime = runtime();
        ItemStack dynamic = dynamicStack(99, 70);
        ItemStack remainder = runtime.itemHandler().insertItem(0, dynamic, false);
        assertEquals(6, remainder.getCount());
        assertEquals(64, runtime.getItem(0).getCount());
        assertEquals(99, runtime.getItem(0).get(DataComponents.MAX_STACK_SIZE));
    }

    // --- merging ---------------------------------------------------------

    @Test
    void mismatchedItemsDoNotMergeAndWholeStackIsRejected() {
        CatalogChestRuntime runtime = runtime();
        runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false);
        ItemStack rejected = runtime.itemHandler().insertItem(0, new ItemStack(Items.GOLD_INGOT, 5), false);
        assertEquals(5, rejected.getCount());
        assertEquals(10, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void partialInsertReturnsExactRemainder() {
        CatalogChestRuntime runtime = runtime();
        ItemStack remainder = runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 100), false);
        assertEquals(36, remainder.getCount());
        assertEquals(64, runtime.getItem(0).getCount());
    }

    @Test
    void sameItemDifferentComponentsDoNotMerge() {
        CatalogChestRuntime runtime = runtime();
        CompoundTag a = new CompoundTag();
        a.putInt("marker", 1);
        CompoundTag b = new CompoundTag();
        b.putInt("marker", 2);

        ItemStack namedA = new ItemStack(Items.DIAMOND, 1);
        namedA.set(DataComponents.CUSTOM_NAME, Component.literal("Equal"));
        namedA.set(DataComponents.CUSTOM_DATA, CustomData.of(a));
        ItemStack namedB = new ItemStack(Items.DIAMOND, 1);
        namedB.set(DataComponents.CUSTOM_NAME, Component.literal("Equal"));
        namedB.set(DataComponents.CUSTOM_DATA, CustomData.of(b));

        runtime.setItem(0, namedA);
        ItemStack rejected = runtime.itemHandler().insertItem(0, namedB, false);
        assertEquals(1, rejected.getCount());
        assertEquals(1, runtime.getItem(0).getCount());
        assertEquals(Component.literal("Equal"), runtime.getItem(0).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(a), runtime.getItem(0).get(DataComponents.CUSTOM_DATA));
    }

    // --- simulation ------------------------------------------------------

    @Test
    void simulatedInsertPreservesLiveContentsDirtyAndCallerStack() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        int dirtyBefore = dirty.get();
        ItemStack caller = new ItemStack(Items.IRON_INGOT, 4);

        ItemStack remainder = runtime.itemHandler().insertItem(0, caller, true);

        assertTrue(remainder.isEmpty());
        assertEquals(3, runtime.getItem(0).getCount());
        assertEquals(4, caller.getCount());
        assertEquals(dirtyBefore, dirty.get(), "simulated insert must not touch the dirty callback");
    }

    @Test
    void simulatedExtractPreservesLiveContentsDirtyCallerAndComponents() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        CompoundTag data = new CompoundTag();
        data.putString("sim", "kept");
        ItemStack stored = new ItemStack(Items.DIAMOND, 5);
        stored.set(DataComponents.CUSTOM_NAME, Component.literal("Sim"));
        stored.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        runtime.setItem(0, stored);
        int dirtyBefore = dirty.get();

        ItemStack simulated = runtime.itemHandler().extractItem(0, 5, true);

        assertEquals(5, simulated.getCount());
        assertEquals(Component.literal("Sim"), simulated.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), simulated.get(DataComponents.CUSTOM_DATA));
        assertEquals(5, runtime.getItem(0).getCount());
        assertEquals(dirtyBefore, dirty.get(), "simulated extract must not touch the dirty callback");

        // Mutating the simulated result must not affect the live inventory.
        simulated.setCount(1);
        simulated.remove(DataComponents.CUSTOM_NAME);
        assertEquals(5, runtime.getItem(0).getCount());
        assertEquals(Component.literal("Sim"), runtime.getItem(0).get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void actualOperationsPreserveFullComponents() {
        CatalogChestRuntime runtime = runtime();
        CompoundTag data = new CompoundTag();
        data.putString("tag", "kept");
        ItemStack stack = new ItemStack(Items.DIAMOND, 2);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Kept"));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        runtime.setItem(0, stack);

        ItemStack extracted = runtime.itemHandler().extractItem(0, 2, false);
        assertEquals(2, extracted.getCount());
        assertEquals(Component.literal("Kept"), extracted.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), extracted.get(DataComponents.CUSTOM_DATA));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void containerAndCapabilityShareImmediateView() {
        CatalogChestRuntime runtime = runtime();
        runtime.itemHandler().insertItem(7, new ItemStack(Items.GOLD_INGOT, 3), false);
        assertEquals(3, runtime.getItem(7).getCount());
        runtime.setItem(8, new ItemStack(Items.EMERALD, 2));
        assertEquals(2, runtime.itemHandler().getStackInSlot(8).getCount());
        assertSame(runtime.getItem(7), runtime.itemHandler().getStackInSlot(7));
    }

    @Test
    void acceptedCallerStackIsCopiedAndSurvivesLaterMerge() {
        CatalogChestRuntime runtime = runtime();
        ItemStack caller = new ItemStack(Items.IRON_INGOT, 10);
        ItemStack remainder = runtime.itemHandler().insertItem(0, caller, false);
        assertTrue(remainder.isEmpty());
        assertEquals(10, caller.getCount(), "accepted caller stack must be unchanged");

        // Mutating the original caller after acceptance must not affect storage.
        caller.setCount(1);
        assertEquals(10, runtime.getItem(0).getCount());

        runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 5), false);
        assertEquals(1, caller.getCount(), "later merge must not mutate the earlier caller stack");
        assertEquals(15, runtime.getItem(0).getCount());
        assertNotSame(caller, runtime.getItem(0));
    }

    @Test
    void rejectedAndPartialInputUnchanged() {
        CatalogChestRuntime runtime = runtime();
        runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 60), false);

        ItemStack rejected = new ItemStack(Items.GOLD_INGOT, 5);
        ItemStack rejectedRemainder = runtime.itemHandler().insertItem(0, rejected, false);
        assertEquals(5, rejected.getCount());
        assertEquals(5, rejectedRemainder.getCount());

        ItemStack partial = new ItemStack(Items.IRON_INGOT, 10);
        ItemStack partialRemainder = runtime.itemHandler().insertItem(0, partial, false);
        assertEquals(10, partial.getCount(), "caller stack must be unchanged on partial insert");
        assertEquals(6, partialRemainder.getCount());
        assertEquals(64, runtime.getItem(0).getCount());
    }

    @Test
    void setItemCopiesCallerStack() {
        CatalogChestRuntime runtime = runtime();
        ItemStack caller = new ItemStack(Items.IRON_INGOT, 4);
        runtime.setItem(0, caller);
        caller.setCount(1);
        assertEquals(4, runtime.getItem(0).getCount());
        assertNotSame(caller, runtime.getItem(0));
    }

    @Test
    void modifiableSetStackInSlotEnforcesBound() {
        CatalogChestRuntime runtime = runtime();
        IItemHandlerModifiable modifiable = (IItemHandlerModifiable) runtime.itemHandler();
        assertThrows(IllegalArgumentException.class,
                () -> modifiable.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 65)));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void extractNonPositiveAmountIsNonMutating() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        int dirtyBefore = dirty.get();

        ItemStack zero = runtime.itemHandler().extractItem(0, 0, false);
        ItemStack negative = runtime.itemHandler().extractItem(0, -3, false);

        assertTrue(zero.isEmpty());
        assertTrue(negative.isEmpty());
        assertEquals(5, runtime.getItem(0).getCount());
        assertEquals(dirtyBefore, dirty.get());
    }

    // --- dirty / read-only ----------------------------------------------

    @Test
    void readsSaveAndSimulationDoNotDirty() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        int dirtyAfterSet = dirty.get();

        runtime.getItem(0);
        runtime.isEmpty();
        runtime.getContainerSize();
        runtime.itemHandler().getStackInSlot(0);
        runtime.itemHandler().getSlotLimit(0);
        runtime.itemHandler().isItemValid(0, new ItemStack(Items.IRON_INGOT));
        runtime.save(REGISTRIES);
        runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 1), true);
        runtime.itemHandler().extractItem(0, 1, true);

        assertEquals(dirtyAfterSet, dirty.get(), "reads/save/simulation must not dirty");
    }

    @Test
    void realAcceptedChangesDirty() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        int start = dirty.get();

        runtime.itemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false);
        assertTrue(dirty.get() > start);

        int afterInsert = dirty.get();
        runtime.itemHandler().extractItem(0, 1, false);
        assertTrue(dirty.get() > afterInsert);

        int afterExtract = dirty.get();
        runtime.clearContent();
        runtime.setItem(1, new ItemStack(Items.DIRT, 1));
        assertTrue(dirty.get() > afterExtract);
    }

    @Test
    void failedLoadDoesNotDirty() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        int dirtyBefore = dirty.get();

        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 42);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void removeItemNoUpdateDoesNotDirtyButClears() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        int dirtyBefore = dirty.get();

        ItemStack removed = runtime.removeItemNoUpdate(0);

        assertEquals(5, removed.getCount());
        assertTrue(runtime.getItem(0).isEmpty());
        assertEquals(dirtyBefore, dirty.get(), "removeItemNoUpdate must not dirty");
    }

    @Test
    void handoffDirtiesOnceThenNoMore() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        int before = dirty.get();

        runtime.takeContentsForRemoval();
        int afterFirst = dirty.get();
        assertEquals(before + 1, afterFirst, "handoff must dirty exactly once");

        runtime.takeContentsForRemoval();
        assertEquals(afterFirst, dirty.get(), "empty handoff must not dirty");
    }

    // --- persistence -----------------------------------------------------

    @Test
    void emptyRoundTrips() {
        CatalogChestRuntime original = runtime();
        CompoundTag tag = original.save(REGISTRIES);

        CatalogChestRuntime restored = runtime();
        restored.load(tag, REGISTRIES);
        assertTrue(restored.isEmpty());
        assertEquals(54, restored.getContainerSize());
    }

    @Test
    void sparseSlotsAndComponentsRoundTripToNewRuntime() {
        CatalogChestRuntime original = runtime();
        original.setItem(0, new ItemStack(Items.IRON_INGOT, 10));

        CompoundTag data = new CompoundTag();
        data.putString("payload", "roundtrip");
        ItemStack named = new ItemStack(Items.DIAMOND, 4);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Sparse"));
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        original.setItem(27, named);
        original.setItem(53, new ItemStack(Items.ENDER_PEARL, 7));

        CompoundTag tag = original.save(REGISTRIES);
        CatalogChestRuntime restored = runtime();
        restored.load(tag, REGISTRIES);

        assertEquals(10, restored.getItem(0).getCount());
        assertEquals(4, restored.getItem(27).getCount());
        assertEquals(Component.literal("Sparse"), restored.getItem(27).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), restored.getItem(27).get(DataComponents.CUSTOM_DATA));
        assertEquals(7, restored.getItem(53).getCount());
        assertEquals(ItemStack.EMPTY, restored.getItem(1));
    }

    @Test
    void corruptSchemaCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 42);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertThrows(IllegalArgumentException.class, () -> runtime.load(null, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void corruptSizeCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 1);
        bad.putInt("size", 9);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void missingItemListCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 1);
        bad.putInt("size", 54);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void wrongTypeItemListCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 1);
        bad.putInt("size", 54);
        bad.putString("Items", "not-a-list");
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void nonCompoundElementListCannotCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag stringList = new ListTag();
        stringList.add(StringTag.valueOf("boom"));
        bad.put("Items", stringList);

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void corruptSlotIndexCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 99);
        bad.getList("Items", Tag.TAG_COMPOUND).add(new ItemStack(Items.STONE, 1).save(REGISTRIES, entry));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void lateInvalidAfterValidPrefixCannotPartiallyCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogChestRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag items = bad.getList("Items", Tag.TAG_COMPOUND);
        items.add(entry(0, new ItemStack(Items.STONE, 1)));
        // Valid-prefix entry then an out-of-range slot to force late failure.
        CompoundTag lateBad = new CompoundTag();
        lateBad.putInt("Slot", 999);
        items.add(new ItemStack(Items.DIRT, 1).save(REGISTRIES, lateBad));

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(7, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertTrue(runtime.getItem(1).isEmpty());
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void duplicateSlotCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.STONE, 1)));
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.DIRT, 1)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void oversizedStackCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.IRON_INGOT, 65)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void invalidItemCannotPartiallyCommit() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 0);
        entry.putString("id", "gt6modern:not_a_registered_item");
        entry.putInt("count", 1);
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    // --- removal ---------------------------------------------------------

    @Test
    void takeContentsConservesStacksAndClears() {
        CatalogChestRuntime runtime = runtime();
        CompoundTag data = new CompoundTag();
        data.putInt("handoff", 7);
        ItemStack diamond = new ItemStack(Items.DIAMOND, 2);
        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("Handoff"));
        diamond.set(DataComponents.CUSTOM_DATA, CustomData.of(data));

        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        runtime.setItem(27, diamond);

        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(2, taken.size());
        assertEquals(5, taken.get(0).getCount());
        assertTrue(taken.get(0).is(Items.IRON_INGOT));
        assertEquals(2, taken.get(1).getCount());
        assertTrue(taken.get(1).is(Items.DIAMOND));
        assertEquals(Component.literal("Handoff"), taken.get(1).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), taken.get(1).get(DataComponents.CUSTOM_DATA));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void repeatedTakeContentsIsEmptyAndLaterSaveIsEmpty() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(5, new ItemStack(Items.GOLD_INGOT, 9));
        runtime.takeContentsForRemoval();

        List<ItemStack> second = runtime.takeContentsForRemoval();
        assertTrue(second.isEmpty());

        CatalogChestRuntime restored = runtime();
        restored.load(runtime.save(REGISTRIES), REGISTRIES);
        assertTrue(restored.isEmpty());
    }

    @Test
    void takeContentsTransfersOwnershipWithoutAliasingLiveInventory() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(1, taken.size());
        assertEquals(3, taken.get(0).getCount());
        taken.get(0).setCount(1);
        assertTrue(runtime.isEmpty());
    }

    // --- validPlayer -----------------------------------------------------

    @Test
    void stillValidDelegatesToOwnerPredicate() {
        AtomicReference<Player> observed = new AtomicReference<>();
        boolean[] result = {false};
        CatalogChestRuntime runtime = new CatalogChestRuntime(
                () -> { },
                player -> {
                    observed.set(player);
                    return result[0];
                });

        assertFalse(runtime.stillValid(null));
        assertNull(observed.get());

        result[0] = true;
        assertTrue(runtime.stillValid(null));
        assertNull(observed.get());

        assertNotNull(runtime.itemHandler());
    }

    private static ItemStack dynamicStack(int maxSize, int count) {
        ItemStack stack = new ItemStack(Items.STONE, count);
        stack.set(DataComponents.MAX_STACK_SIZE, maxSize);
        return stack;
    }

    private static CompoundTag validTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("size", 54);
        tag.put("Items", new ListTag());
        return tag;
    }

    private static CompoundTag entry(int slot, ItemStack stack) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", slot);
        return (CompoundTag) stack.save(REGISTRIES, entry);
    }
}
