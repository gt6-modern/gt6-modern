// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import static org.gt6modern.neoforge.attachment.RobotArmCoverRuntimeTest.configuration;
import static org.gt6modern.neoforge.attachment.RobotArmCoverRuntimeTest.named;
import static org.gt6modern.neoforge.attachment.RobotArmCoverRuntimeTest.shortTarget;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.CatalogBookshelfRuntime;
import org.gt6modern.neoforge.machine.CatalogDrawerRuntime;
import org.gt6modern.neoforge.machine.CatalogHopperRuntime;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class RobotArmItemEndpointsTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void designatedVanillaSlotUsesRawIndexAndAnyFacePermissionWithoutAccessibleArrayRemapping() {
        var container = new OrderedContainer();
        container.setItem(1, named(12));
        var designated = RobotArmItemEndpoints.vanilla(container, Direction.EAST, true, true);
        var ordinary = RobotArmItemEndpoints.vanilla(container, Direction.EAST, false, true);
        assertEquals(3, designated.getSlots());
        assertEquals(2, ordinary.getSlots());
        assertTrue(ordinary.getStackInSlot(1).isEmpty(), "normal view slot 1 maps to raw 0");
        assertEquals(12, designated.getStackInSlot(1).getCount());
        assertEquals(4, designated.extractItem(1, 4, true).getCount());
        assertEquals(12, container.getItem(1).getCount());
        assertEquals(4, designated.insertItem(1, named(4), false).getCount(), "simulation grants no return allowance");
        var target = shortTarget(3);
        assertEquals(3, RobotArmCoverRuntime.move(designated, target, configuration(-2)));
        assertEquals(9, container.getItem(1).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(named(9), container.getItem(1)));
        assertTrue(container.getItem(0).isEmpty());
        assertTrue(container.getItem(2).isEmpty());
    }

    @Test void otherVanillaEndpointKeepsDeclaredSidedOrder() {
        var source = new OrderedContainer();
        source.setItem(0, new ItemStack(Items.STONE, 12));
        source.setItem(2, new ItemStack(Items.DIRT, 7));
        var target = new ItemStackHandler(1);
        assertEquals(7, RobotArmCoverRuntime.move(
            RobotArmItemEndpoints.vanilla(source, Direction.EAST, false, true), target, configuration(0)));
        assertTrue(target.getStackInSlot(0).is(Items.DIRT));
        assertEquals(12, source.getItem(0).getCount());
        assertTrue(source.getItem(2).isEmpty());
    }

    @Test void designatedVanillaInsertStillRequiresSlotValidityAndSomeRealFace() {
        var container = new OrderedContainer();
        var target = RobotArmItemEndpoints.vanilla(container, Direction.EAST, true, false);
        assertTrue(target.insertItem(1, named(4), true).isEmpty());
        assertTrue(container.getItem(1).isEmpty());
        assertTrue(target.insertItem(1, named(4), false).isEmpty());
        assertEquals(4, container.getItem(1).getCount());
        container.allowSelected = false;
        assertEquals(1, target.insertItem(1, named(1), false).getCount());
        var source = RobotArmItemEndpoints.vanilla(container, Direction.EAST, true, true);
        assertTrue(source.extractItem(1, 4, true).isEmpty());
        container.allowSelected = true;
        container.slotValid = false;
        assertEquals(1, target.insertItem(1, named(1), false).getCount());
        assertEquals(4, container.getItem(1).getCount());
    }

    @Test void ownedReturnRejectsDifferentComponentsDifferentSlotAndOverReturn() {
        var container = new OrderedContainer();
        container.setItem(1, named(12));
        var source = RobotArmItemEndpoints.vanilla(container, Direction.EAST, true, true);
        var extracted = source.extractItem(1, 6, false);
        assertEquals(6, extracted.getCount());
        assertEquals(1, source.insertItem(1, new ItemStack(Items.DIAMOND), false).getCount());
        assertEquals(1, source.insertItem(0, extracted.copyWithCount(1), false).getCount());
        assertEquals(7, source.insertItem(1, extracted.copyWithCount(7), false).getCount());
        assertTrue(source.insertItem(1, extracted, true).isEmpty());
        assertEquals(6, container.getItem(1).getCount());
        assertTrue(source.insertItem(1, extracted, false).isEmpty());
        assertEquals(12, container.getItem(1).getCount());
        assertEquals(1, source.insertItem(1, extracted.copyWithCount(1), false).getCount());
    }

    @Test void queueDesignatedLastSlotIsRawLastRatherThanSidedOneAndRestoresThere() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("8200191");
        var queue = new CatalogHopperRuntime(true, 5, () -> {}, player -> true, () -> Direction.NORTH, () -> true);
        fixtureRuntime(host, "hopper", queue);
        queue.setItem(1, new ItemStack(Items.DIRT, 7));
        queue.setItem(4, named(12));
        var source = RobotArmItemEndpoints.local(host, Direction.NORTH, true, true);
        assertNotNull(source);
        assertEquals(5, source.getSlots());
        assertEquals(0, RobotArmCoverRuntime.move(source, new ItemStackHandler(1), configuration(-2)));
        assertEquals(7, queue.getItem(1).getCount());
        assertEquals(3, RobotArmCoverRuntime.move(source, shortTarget(3), configuration(-5)));
        assertEquals(9, queue.getItem(4).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(named(9), queue.getItem(4)));
        assertEquals(7, queue.getItem(1).getCount());
        assertTrue(queue.getItem(0).isEmpty());
        var target = RobotArmItemEndpoints.local(host, Direction.NORTH, true, false);
        assertEquals(1, target.insertItem(4, new ItemStack(Items.STONE), false).getCount());
        assertTrue(target.insertItem(0, new ItemStack(Items.STONE), false).isEmpty());
    }

    @Test void queueOtherEndpointStillUsesPhysicalFaceAndMappedOutputSlot() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("8200191");
        var queue = new CatalogHopperRuntime(true, 5, () -> {}, player -> true, () -> Direction.NORTH, () -> true);
        fixtureRuntime(host, "hopper", queue);
        queue.setItem(4, named(12));
        var front = RobotArmItemEndpoints.local(host, Direction.NORTH, false, true);
        assertEquals(2, front.getSlots());
        assertEquals(0, RobotArmCoverRuntime.move(front, new ItemStackHandler(1), configuration(0)));
        var up = RobotArmItemEndpoints.local(host, Direction.UP, false, true);
        assertEquals(12, up.getStackInSlot(1).getCount());
        assertEquals(3, RobotArmCoverRuntime.move(up, shortTarget(3), configuration(0)));
        assertEquals(9, queue.getItem(4).getCount());
        assertTrue(queue.getItem(1).isEmpty());
    }

    @Test void drawerDesignatedViewHasAll144RawSlotsWhileOtherViewKeepsMappedSides() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("4000185");
        var drawer = new CatalogDrawerRuntime(() -> {}, player -> true, () -> Direction.NORTH, () -> true);
        fixtureRuntime(host, "drawer", drawer);
        drawer.setSidedAccess(true);
        drawer.setItem(143, named(12));
        var up = RobotArmItemEndpoints.local(host, Direction.UP, false, true);
        assertEquals(72, up.getSlots());
        var raw = RobotArmItemEndpoints.local(host, Direction.UP, true, true);
        assertEquals(144, raw.getSlots());
        assertEquals(3, RobotArmCoverRuntime.move(raw, shortTarget(3), configuration(-144)));
        assertEquals(9, drawer.getItem(143).getCount());
        drawer.setItem(72, new ItemStack(Items.STONE, 7));
        drawer.setItem(0, new ItemStack(Items.DIRT, 5));
        var down = RobotArmItemEndpoints.local(host, Direction.DOWN, false, true);
        var target = new ItemStackHandler(1);
        assertEquals(7, RobotArmCoverRuntime.move(down, target, configuration(0)));
        assertTrue(target.getStackInSlot(0).is(Items.STONE));
        assertEquals(5, drawer.getItem(0).getCount());
        assertEquals(9, drawer.getItem(143).getCount());
    }

    @Test void drawerAnyFaceNeverBypassesCoversThatDenyEveryFace() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("4000185");
        fixtureRuntime(host, "drawer", new CatalogDrawerRuntime(() -> {}, player -> true, () -> Direction.NORTH, () -> true));
        var id = AttachmentId.gt6Modern("cover_robot_arm_12080");
        for (var side : AttachmentSide.values()) host.attachments().install(side, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
        var target = RobotArmItemEndpoints.local(host, Direction.NORTH, true, false);
        assertEquals(1, target.insertItem(143, new ItemStack(Items.DIAMOND), false).getCount());
        host.attachments().remove(AttachmentSide.WEST);
        assertTrue(target.insertItem(143, new ItemStack(Items.DIAMOND), false).isEmpty());
    }

    @Test void bookshelfRawSelectionRetainsSingleItemAndManualOnlyRules() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("7000226");
        var shelf = new CatalogBookshelfRuntime(() -> {}, () -> {}, () -> true, (side, stack) -> true, (side, stack) -> true);
        fixtureRuntime(host, "bookshelf", shelf);
        var target = RobotArmItemEndpoints.local(host, Direction.EAST, true, false);
        assertEquals(28, target.getSlots());
        assertEquals(3, target.insertItem(27, new ItemStack(Items.BOOK, 4), false).getCount());
        assertEquals(1, target.insertItem(26, new ItemStack(Items.DIAMOND), false).getCount());
        assertEquals(1, RobotArmCoverRuntime.move(RobotArmItemEndpoints.local(host, Direction.EAST, true, true),
            new ItemStackHandler(1), configuration(-28)));
        for (var item : List.of(Items.COBBLESTONE, Items.REDSTONE_TORCH, Items.LEVER, Items.STONE_BUTTON, Items.OAK_BUTTON)) {
            assertTrue(target.insertItem(0, new ItemStack(item), false).isEmpty());
            assertEquals(0, RobotArmCoverRuntime.move(RobotArmItemEndpoints.local(host, Direction.EAST, true, true),
                new ItemStackHandler(1), configuration(-1)));
            assertTrue(shelf.stackInSlot(0).is(item));
            assertTrue(shelf.retrieve(0, new net.minecraft.world.entity.player.Inventory(null)));
        }
    }

    @Test void massRawInputZeroOutputOnePreserveWholeCountAndSnapshotRollback() throws Exception {
        for (int accepted : new int[] {0, 3, 12}) {
            var host = RobotArmCoverHostContractTest.machine("6000186");
            var mass = new CatalogMassStorageRuntime(1000, () -> {}, () -> true);
            fixtureRuntime(host, "massStorage", mass);
            mass.setMode(MassStorageState.MODE_RESET_FILTER);
            assertTrue(mass.insert(named(12), false).isEmpty());
            var before = mass.save(REGISTRIES);
            var source = RobotArmItemEndpoints.local(host, Direction.EAST, true, true);
            assertEquals(2, source.getSlots());
            assertTrue(source.getStackInSlot(0).isEmpty());
            assertEquals(12, source.getStackInSlot(1).getCount());
            assertEquals(0, RobotArmCoverRuntime.move(source, new ItemStackHandler(1), configuration(-1)));
            var target = shortTarget(accepted);
            assertEquals(accepted, RobotArmCoverRuntime.move(source, target, configuration(-2)));
            assertEquals(12 - accepted, mass.wholeCount());
            assertEquals(12, mass.wholeCount() + target.getStackInSlot(0).getCount());
            assertEquals(MassStorageState.MODE_RESET_FILTER, mass.mode());
            if (accepted == 0) assertEquals(before, mass.save(REGISTRIES));
            if (accepted < 12) assertTrue(ItemStack.isSameItemSameComponents(named(1), mass.filterStack()));
            else assertTrue(mass.filterStack().isEmpty());
            assertEquals(1, source.insertItem(0, named(1), false).getCount());
        }
        var host = RobotArmCoverHostContractTest.machine("6000186");
        var mass = new CatalogMassStorageRuntime(1000, () -> {}, () -> true);
        fixtureRuntime(host, "massStorage", mass);
        assertTrue(mass.insert(named(150), false).isEmpty());
        var source = RobotArmItemEndpoints.local(host, Direction.EAST, true, true);
        assertEquals(150, source.getStackInSlot(1).getCount(), "virtual output exposes whole count, not one stack");
        assertEquals(3, RobotArmCoverRuntime.move(source, shortTarget(3), configuration(-2)));
        assertEquals(147, mass.wholeCount());
        var destination = RobotArmItemEndpoints.local(host, Direction.DOWN, true, false);
        mass.setMode(MassStorageState.MODE_AUTO_OUTPUT);
        assertTrue(destination.insertItem(0, named(1), false).isEmpty(), "some non-bottom face permits input");
        assertEquals(1, destination.insertItem(1, named(1), false).getCount());
        mass.setMode(MassStorageState.MODE_SEALED);
        assertEquals(0, RobotArmCoverRuntime.move(source, new ItemStackHandler(1), configuration(-2)));
    }

    @Test void massRollbackPreservesFractionalMaterialUnitsAndFilter() throws Exception {
        var host = RobotArmCoverHostContractTest.machine("6000186");
        var mass = new CatalogMassStorageRuntime(1000, () -> {}, () -> true);
        fixtureRuntime(host, "massStorage", mass);
        var copper = MaterialId.gt6Modern("copper");
        assertTrue(mass.insert(MaterialFormStacks.create(copper, "dust", 12), false).isEmpty());
        assertTrue(mass.insert(MaterialFormStacks.create(copper, "dust_tiny", 1), false).isEmpty());
        mass.setMode(MassStorageState.MODE_RESET_FILTER);
        var before = mass.save(REGISTRIES);
        long units = mass.partialUnits();
        assertTrue(units > 0);
        var source = RobotArmItemEndpoints.local(host, Direction.EAST, true, true);
        assertEquals(0, RobotArmCoverRuntime.move(source, shortTarget(0), configuration(-2)));
        assertEquals(before, mass.save(REGISTRIES));
        assertEquals(3, RobotArmCoverRuntime.move(source, shortTarget(3), configuration(-2)));
        assertEquals(9, mass.wholeCount());
        assertEquals(units, mass.partialUnits());
    }

    @Test void pipeSimulationIsPureAndAcceptedPhysicalFaceBecomesItsOrigin() {
        var pipe = pipe();
        var target = RobotArmItemEndpoints.local(pipe, Direction.WEST, true, false);
        var before = pipe.saveWithoutMetadata(REGISTRIES);
        assertTrue(target.insertItem(0, named(12), true).isEmpty());
        assertEquals(before, pipe.saveWithoutMetadata(REGISTRIES));
        assertTrue(target.insertItem(0, named(12), false).isEmpty());
        assertEquals("west", pipe.saveWithoutMetadata(REGISTRIES).getCompound("gt6modern_catalog_item_pipe").getString("received_from"));
        var source = RobotArmItemEndpoints.local(pipe, Direction.EAST, true, true);
        assertEquals(3, RobotArmCoverRuntime.move(source, shortTarget(3), configuration(-1)));
        assertEquals(9, pipe.itemHandler(Direction.EAST).getStackInSlot(0).getCount());
        assertEquals("west", pipe.saveWithoutMetadata(REGISTRIES).getCompound("gt6modern_catalog_item_pipe").getString("received_from"));
        assertTrue(ItemStack.isSameItemSameComponents(named(9), pipe.itemHandler(Direction.EAST).getStackInSlot(0)));
        assertEquals(1, target.insertItem(0, named(1), false).getCount(), "public occupied-slot input remains denied");
    }

    @Test void deniedPhysicalPipeFaceUsesFirstAcceptingFaceWithoutSimulationOriginChanges() {
        var pipe = pipe();
        var id = AttachmentId.gt6Modern("cover_robot_arm_12080");
        pipe.attachments().install(AttachmentSide.WEST, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
        var target = RobotArmItemEndpoints.local(pipe, Direction.WEST, true, false);
        var before = pipe.saveWithoutMetadata(REGISTRIES);
        assertTrue(target.insertItem(0, named(1), true).isEmpty());
        assertEquals(before, pipe.saveWithoutMetadata(REGISTRIES));
        assertTrue(target.insertItem(0, named(1), false).isEmpty());
        assertEquals("down", pipe.saveWithoutMetadata(REGISTRIES).getCompound("gt6modern_catalog_item_pipe").getString("received_from"));
    }

    @Test void brassPipeOwnedRollbackPreservesComponentsAndPhysicalOrigin() {
        var pipe = new BrassItemPipeBlockEntity(BlockPos.ZERO, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        assertTrue(RobotArmCoverHosts.supports(pipe));
        assertTrue(RobotArmCoverHosts.isItemPipe(pipe));
        var target = RobotArmItemEndpoints.local(pipe, Direction.WEST, true, false);
        var before = pipe.saveWithoutMetadata(REGISTRIES);
        assertTrue(target.insertItem(0, named(12), true).isEmpty());
        assertEquals(before, pipe.saveWithoutMetadata(REGISTRIES));
        assertTrue(target.insertItem(0, named(12), false).isEmpty());
        assertEquals(3, RobotArmCoverRuntime.move(RobotArmItemEndpoints.local(pipe, Direction.EAST, true, true),
            shortTarget(3), configuration(-1)));
        assertEquals(9, pipe.itemHandler(Direction.EAST).getStackInSlot(0).getCount());
        assertEquals("west", pipe.saveWithoutMetadata(REGISTRIES).getCompound("gt6modern_item_pipe").getString("received_from"));
        assertTrue(ItemStack.isSameItemSameComponents(named(9), pipe.itemHandler(Direction.EAST).getStackInSlot(0)));
    }

    private static CatalogTransportBlockEntity pipe() {
        var definition = CompleteTransportCatalog.loadDefault().byLegacyId(25002).orElseThrow();
        return new CatalogTransportBlockEntity(BlockPos.ZERO,
            Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(definition.id().toString())).get().defaultBlockState());
    }

    /** Adapter-only fixture: keep the exact registered host class and real native runtime,
     * replacing its world-liveness callback with an explicit live unit-test callback.
     * Loaded/current-owner behavior is tested by the native server suite. */
    private static void fixtureRuntime(MachineBlockEntity host, String field, Object runtime) throws Exception {
        var target = MachineBlockEntity.class.getDeclaredField(field);
        target.setAccessible(true);
        target.set(host, runtime);
    }

    private static final class OrderedContainer extends SimpleContainer implements WorldlyContainer {
        boolean allowSelected = true;
        boolean slotValid = true;
        OrderedContainer() { super(3); }
        @Override public int[] getSlotsForFace(Direction side) { return new int[] {2, 0}; }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slotValid; }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == 1 ? allowSelected && side == Direction.UP : side == Direction.EAST;
        }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == 1 ? allowSelected && side == Direction.NORTH : side == Direction.EAST;
        }
    }
}
