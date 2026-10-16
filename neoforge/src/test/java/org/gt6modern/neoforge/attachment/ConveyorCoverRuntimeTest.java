// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.ConveyorCoverProfile;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.junit.jupiter.api.Test;

class ConveyorCoverRuntimeTest {
    @Test void firstPairStopsAfterOneRatherThanFillingNextDestination() {
        var source = inventory(2, new ItemStack(Items.STONE, 64));
        source.setStackInSlot(1, new ItemStack(Items.DIRT, 64));
        var target = inventory(2, new ItemStack(Items.STONE, 63));
        assertEquals(1, ConveyorCoverRuntime.move(owned(source), target));
        assertEquals(63, source.getStackInSlot(0).getCount());
        assertEquals(64, source.getStackInSlot(1).getCount());
        assertTrue(target.getStackInSlot(1).isEmpty());
    }

    @Test void sourceOrderAndAllThreeTargetLimitsAreReal() {
        var source = inventory(2, new ItemStack(Items.DIRT, 65));
        source.setStackInSlot(1, new ItemStack(Items.STONE, 12));
        var target = inventory(1, new ItemStack(Items.STONE, 60));
        assertEquals(4, ConveyorCoverRuntime.move(owned(source), target));
        assertEquals(65, source.getStackInSlot(0).getCount());
        assertEquals(8, source.getStackInSlot(1).getCount());
        var large = new ItemStackHandler(1) { @Override public int getSlotLimit(int slot) { return 1000000; } };
        assertEquals(64, ConveyorCoverRuntime.move(owned(source), large));
        assertEquals(1, source.getStackInSlot(0).getCount());
        var pearls = inventory(1, new ItemStack(Items.ENDER_PEARL, 16));
        assertEquals(16, ConveyorCoverRuntime.move(owned(pearls), new ItemStackHandler(1)));
        var sword = inventory(1, new ItemStack(Items.IRON_SWORD));
        assertEquals(1, ConveyorCoverRuntime.move(owned(sword), new ItemStackHandler(1)));
        var limited = new ItemStackHandler(1) { @Override public int getSlotLimit(int slot) { return 3; } };
        assertEquals(3, ConveyorCoverRuntime.move(owned(inventory(1, new ItemStack(Items.DIRT, 12))), limited));
    }

    @Test void fullComponentsAreNotMixedAndOriginalStackIsNotMutatedBySimulation() {
        ItemStack named = new ItemStack(Items.DIAMOND, 12);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));
        var raw = inventory(1, named);
        var source = owned(raw);
        var target = inventory(1, new ItemStack(Items.DIAMOND, 12));
        assertEquals(0, ConveyorCoverRuntime.move(source, target));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        var simulated = source.extractItem(0, 8, true);
        assertEquals(8, simulated.getCount());
        assertEquals(12, raw.getStackInSlot(0).getCount());
        // Simulating extraction never grants a privileged restoration allowance.
        assertEquals(8, source.insertItem(0, simulated, false).getCount());
        assertEquals(Component.literal("kept"), raw.getStackInSlot(0).get(DataComponents.CUSTOM_NAME));
    }

    @Test void allTenRealOneWayCoverPoliciesRestoreRejectedAndShortExecution() {
        for (var profile : ConveyorCoverProfile.all()) {
            var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            covers.install(AttachmentSide.EAST, Gt6Attachments.REGISTRY.require(profile.id()).defaultAttachment());
            var raw = inventory(1, new ItemStack(Items.STONE, 64));
            IItemHandler publicFace = new PolicyGatedItemHandler(raw, covers, AttachmentSide.EAST);
            assertEquals(1, publicFace.insertItem(0, new ItemStack(Items.STONE), true).getCount());
            var source = ConveyorCoverHosts.ownedSource(publicFace, (slot, stack) -> raw.insertItem(slot, stack, false));
            assertEquals(0, ConveyorCoverRuntime.move(source, shortTarget(0)));
            assertEquals(64, raw.getStackInSlot(0).getCount());
            var shortTarget = shortTarget(3);
            assertEquals(3, ConveyorCoverRuntime.move(source, shortTarget));
            assertEquals(61, raw.getStackInSlot(0).getCount());
            assertEquals(3, shortTarget.getStackInSlot(0).getCount());
            assertEquals(1, publicFace.insertItem(0, new ItemStack(Items.STONE), false).getCount());
        }
    }

    @Test void shortExtractionAndExceptionBeforeDestinationCommitRestoreExactly() {
        var raw = new ItemStackHandler(1) {
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return super.extractItem(slot, simulate ? amount : Math.min(2, amount), simulate);
            }
        };
        raw.setStackInSlot(0, new ItemStack(Items.STONE, 12));
        assertEquals(0, ConveyorCoverRuntime.move(owned(raw), new ItemStackHandler(1)));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        var normal = inventory(1, new ItemStack(Items.STONE, 12));
        var throwsBefore = new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!simulate) throw new IllegalArgumentException("before commit");
                return ItemStack.EMPTY;
            }
        };
        assertThrows(IllegalArgumentException.class, () -> ConveyorCoverRuntime.move(owned(normal), throwsBefore));
        assertEquals(12, normal.getStackInSlot(0).getCount());
    }

    @Test void massVirtualOutputResetFilterRestoresOnlyUndeliveredComponents() {
        for (int accepted : new int[] {0, 3, 12}) {
            var dirty = new AtomicInteger();
            var mass = new CatalogMassStorageRuntime(100, dirty::incrementAndGet, () -> true);
            mass.setMode(MassStorageState.MODE_RESET_FILTER);
            ItemStack named = new ItemStack(Items.DIAMOND, 12);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("mass"));
            mass.insert(named, false);
            var target = shortTarget(accepted);
            assertEquals(accepted, ConveyorCoverRuntime.move(mass.conveyorSource(mass.itemHandler(Direction.EAST)), target));
            assertEquals(12 - accepted, mass.wholeCount());
            assertEquals(0, mass.partialUnits());
            assertEquals(MassStorageState.MODE_RESET_FILTER, mass.mode());
            if (accepted < 12) assertEquals(named.get(DataComponents.CUSTOM_NAME), mass.filterStack().get(DataComponents.CUSTOM_NAME));
            else assertTrue(mass.filterStack().isEmpty());
            assertEquals(12, mass.wholeCount() + target.getStackInSlot(0).getCount());
            assertEquals(1, mass.itemHandler(Direction.EAST).insertItem(1, new ItemStack(Items.DIAMOND), false).getCount());
        }
    }

    @Test void bookshelfNestedCoverPredicateCannotBlockOwnedReturn() {
        var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var id = org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_conveyor_12049");
        covers.install(AttachmentSide.EAST, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
        var bookshelf = new org.gt6modern.neoforge.machine.CatalogBookshelfRuntime(() -> {}, () -> {}, () -> true,
            (side, stack) -> side == null || covers.allowsItemInsert(AttachmentDirections.attachmentSide(side), stack),
            (side, stack) -> side == null || covers.allowsItemExtract(AttachmentDirections.attachmentSide(side), stack));
        assertTrue(bookshelf.itemHandler(null).insertItem(0, new ItemStack(Items.BOOK), false).isEmpty());
        var publicFace = new PolicyGatedItemHandler(bookshelf.itemHandler(Direction.EAST), covers, AttachmentSide.EAST);
        var source = ConveyorCoverHosts.ownedSource(publicFace,
            (slot, stack) -> bookshelf.itemHandler(null).insertItem(slot, stack, false));
        assertEquals(0, ConveyorCoverRuntime.move(source, shortTarget(0)));
        assertEquals(1, bookshelf.itemHandler(Direction.EAST).getStackInSlot(0).getCount());
        assertEquals(1, publicFace.insertItem(0, new ItemStack(Items.BOOK), false).getCount());
    }

    @Test void sealedMassHasNoExtractionAndReturnViewCannotInjectFreshItems() {
        var mass = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
        mass.insert(new ItemStack(Items.STONE, 12), false);
        mass.setMode(MassStorageState.MODE_SEALED);
        var source = mass.conveyorSource(mass.itemHandler(Direction.EAST));
        assertEquals(0, ConveyorCoverRuntime.move(source, new ItemStackHandler(1)));
        assertEquals(12, source.insertItem(1, new ItemStack(Items.STONE, 12), false).getCount());
        assertEquals(12, mass.wholeCount());
    }

    @Test void poolOnlyAcceptsAvailableCapacityAndSimulationIsPure() {
        var pool = new EnderGarbageItemPool();
        var stack = new ItemStack(Items.DIAMOND, 64);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("shared pool"));
        assertTrue(pool.deposit(stack, Integer.MAX_VALUE - 3));
        pool.setDirty(false);
        assertEquals(3, pool.depositAccepted(stack, 64, true));
        assertFalse(pool.isDirty());
        assertEquals(Integer.MAX_VALUE - 3, pool.getQuantityInSlot(0));
        assertEquals(3, pool.depositAccepted(stack, 64, false));
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
        assertEquals(0, pool.depositAccepted(stack, 64, false));
        assertEquals(Component.literal("shared pool"), pool.extractItem(0, 1, false).get(DataComponents.CUSTOM_NAME));
    }

    static ItemStackHandler shortTarget(int count) {
        return new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) return ItemStack.EMPTY;
                int accepted = Math.min(count, stack.getCount());
                if (accepted > 0) super.insertItem(slot, stack.copyWithCount(accepted), false);
                return stack.copyWithCount(stack.getCount() - accepted);
            }
        };
    }
    static ItemStackHandler inventory(int size, ItemStack stack) {
        var inventory = new ItemStackHandler(size); inventory.setStackInSlot(0, stack); return inventory;
    }
    static IItemHandler owned(ItemStackHandler inventory) {
        return ConveyorCoverHosts.ownedSource(inventory, (slot, stack) -> inventory.insertItem(slot, stack, false));
    }
}
