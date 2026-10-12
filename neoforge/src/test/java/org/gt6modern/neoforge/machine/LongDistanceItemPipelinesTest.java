// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Adapter ownership/slot contracts; live capability, claims and chunk lifecycle are covered in GameTests. */
class LongDistanceItemPipelinesTest {
    @Test void disconnectedStoppedAndRemovedSourcesNeverExposeStorageOrConsumeItems() {
        for (boolean stopped : new boolean[] {false, true}) {
            var source = source();
            source.setStopped(stopped);
            source.setTargetHint(new BlockPos(100, 80, 100));
            for (boolean removed : new boolean[] {false, true}) {
                if (removed) source.setRemoved();
                assertEquals(0, LongDistanceItemPipelines.slots(source));
                for (int slot : new int[] {-1, 0, 1, Integer.MAX_VALUE}) {
                    assertTrue(LongDistanceItemPipelines.stackInSlot(source, slot).isEmpty());
                    assertEquals(0, LongDistanceItemPipelines.slotLimit(source, slot));
                    ItemStack offered = named(19, "caller-owned");
                    assertFalse(LongDistanceItemPipelines.valid(source, slot, offered));
                    for (boolean simulate : new boolean[] {false, true}) {
                        assertTrue(ItemStack.matches(offered, LongDistanceItemPipelines.insert(source, slot, offered, simulate)));
                        assertEquals(19, offered.getCount());
                    }
                }
                assertFalse(LongDistanceItemPipelines.inspect(source).hasLoadedTarget());
                assertTrue(LongDistanceItemPipelines.inspect(source).sender().isEmpty());
                LongDistanceItemPipelines.rescan(source);
                assertEquals(stopped, source.stopped());
            }
        }
    }

    @Test void heldAllSidedFacadesCannotExtractEvenWithAStoredTargetHint() {
        var source = source();
        source.setTargetHint(new BlockPos(100, 80, 100));
        for (Direction side : Direction.values()) {
            var handler = source.itemHandler(side);
            assertNotNull(handler);
            assertSame(handler, source.itemHandler(side));
            for (boolean simulate : new boolean[] {false, true}) {
                assertTrue(handler.extractItem(0, 64, simulate).isEmpty());
            }
        }
        assertTrue(source.itemHandler(null).extractItem(0, 64, false).isEmpty());
        assertTrue(source.itemHandler(null).extractItem(0, 64, true).isEmpty());
    }

    @Test void partialSimulationAndExecutionPreserveExactRemainderAndComponents() {
        var destination = new ItemStackHandler(1) {
            @Override public int getSlotLimit(int slot) { return 16; }
        };
        destination.setStackInSlot(0, named(13, "same component"));
        ItemStack offered = named(7, "same component");
        ItemStack before = offered.copy();
        assertEquals(16, LongDistanceItemPipelines.slotLimit(destination, 0));
        assertTrue(LongDistanceItemPipelines.valid(destination, 0, offered));
        ItemStack simulated = LongDistanceItemPipelines.insert(destination, 0, offered, true);
        assertTrue(ItemStack.matches(named(4, "same component"), simulated));
        assertEquals(13, destination.getStackInSlot(0).getCount());
        assertTrue(ItemStack.matches(before, offered));
        ItemStack remainder = LongDistanceItemPipelines.insert(destination, 0, offered, false);
        assertTrue(ItemStack.matches(simulated, remainder));
        assertEquals(16, destination.getStackInSlot(0).getCount());
        assertTrue(ItemStack.matches(before, offered));
        assertTrue(ItemStack.matches(offered, LongDistanceItemPipelines.insert(destination, 0, offered, false)));
    }

    @Test void differentComponentsAreNotCollapsedAndRejectedItemsRemainCallerOwned() {
        var destination = new ItemStackHandler(1);
        destination.setStackInSlot(0, named(2, "stored"));
        ItemStack offered = named(7, "different");
        ItemStack remainder = LongDistanceItemPipelines.insert(destination, 0, offered, false);
        assertTrue(ItemStack.matches(offered, remainder));
        remainder.setCount(1);
        assertEquals(7, offered.getCount());
        assertTrue(ItemStack.matches(named(2, "stored"), destination.getStackInSlot(0)));
    }

    @Test void emptyAndFullyAcceptedOffersHaveEmptyRemainders() {
        var destination = new ItemStackHandler(1);
        assertTrue(LongDistanceItemPipelines.insert(destination, 0, ItemStack.EMPTY, false).isEmpty());
        ItemStack offered = named(7, "accepted");
        assertTrue(LongDistanceItemPipelines.insert(destination, 0, offered, true).isEmpty());
        assertTrue(destination.getStackInSlot(0).isEmpty());
        assertTrue(LongDistanceItemPipelines.insert(destination, 0, offered, false).isEmpty());
        assertTrue(ItemStack.matches(offered, destination.getStackInSlot(0)));
        assertEquals(7, offered.getCount());
    }

    @Test void readsAreCopiesOfTheCurrentDestinationStack() {
        var destination = new ItemStackHandler(1);
        destination.setStackInSlot(0, named(12, "original"));
        ItemStack read = LongDistanceItemPipelines.stackInSlot(destination, 0);
        read.setCount(1);
        read.set(DataComponents.CUSTOM_NAME, Component.literal("changed outside"));
        assertTrue(ItemStack.matches(named(12, "original"), destination.getStackInSlot(0)));
        destination.setStackInSlot(0, named(3, "replacement"));
        assertTrue(ItemStack.matches(named(3, "replacement"), LongDistanceItemPipelines.stackInSlot(destination, 0)));
    }

    @Test void invalidSlotsNeverReachDestinationSlotOperations() {
        var destination = new ItemStackHandler(1);
        destination.setStackInSlot(0, named(12, "untouched"));
        ItemStack offered = named(7, "offered");
        for (int slot : new int[] {-1, 1, Integer.MAX_VALUE}) {
            assertTrue(LongDistanceItemPipelines.stackInSlot(destination, slot).isEmpty());
            assertEquals(0, LongDistanceItemPipelines.slotLimit(destination, slot));
            assertFalse(LongDistanceItemPipelines.valid(destination, slot, offered));
            for (boolean simulate : new boolean[] {false, true}) {
                assertTrue(ItemStack.matches(offered, LongDistanceItemPipelines.insert(destination, slot, offered, simulate)));
            }
        }
        assertEquals(7, offered.getCount());
        assertEquals(12, destination.getStackInSlot(0).getCount());
    }

    @Test void vanillaInventoryWrapperCannotMutateTheCallersOfferedStack() {
        var inventory = new SimpleContainer(1);
        inventory.setItem(0, named(60, "vanilla"));
        var destination = new InvWrapper(inventory);
        ItemStack offered = named(9, "vanilla");
        ItemStack before = offered.copy();
        ItemStack simulated = LongDistanceItemPipelines.insert(destination, 0, offered, true);
        assertTrue(ItemStack.matches(named(5, "vanilla"), simulated));
        assertEquals(60, inventory.getItem(0).getCount());
        assertTrue(ItemStack.matches(before, offered));
        ItemStack executed = LongDistanceItemPipelines.insert(destination, 0, offered, false);
        assertTrue(ItemStack.matches(simulated, executed));
        assertEquals(64, inventory.getItem(0).getCount());
        assertTrue(ItemStack.matches(before, offered));
        ItemStack read = LongDistanceItemPipelines.stackInSlot(destination, 0);
        read.shrink(5);
        assertEquals(64, inventory.getItem(0).getCount());
    }

    private static ItemStack named(int count, String name) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static LongDistanceItemPipelineBlockEntity source() {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/10060")).get();
        return new LongDistanceItemPipelineBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
