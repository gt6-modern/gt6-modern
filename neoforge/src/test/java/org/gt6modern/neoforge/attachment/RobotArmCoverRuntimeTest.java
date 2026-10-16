// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.RobotArmCoverProfile.Configuration;
import org.junit.jupiter.api.Test;

class RobotArmCoverRuntimeTest {
    @Test void selectedSourceIsTheRawSlotAndOnlyTheFirstDestinationPairMoves() {
        var raw = new ItemStackHandler(3);
        raw.setStackInSlot(0, new ItemStack(Items.DIRT, 12));
        raw.setStackInSlot(2, new ItemStack(Items.STONE, 64));
        var target = new ItemStackHandler(2);
        target.setStackInSlot(0, new ItemStack(Items.STONE, 63));
        assertEquals(1, RobotArmCoverRuntime.move(owned(raw), target, configuration(-3)));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        assertEquals(63, raw.getStackInSlot(2).getCount());
        assertEquals(64, target.getStackInSlot(0).getCount());
        assertTrue(target.getStackInSlot(1).isEmpty());
    }

    @Test void selectedDestinationSkipsIncompatibleSourceAndNeverFallsBackToAnotherTarget() {
        var source = new ItemStackHandler(3);
        source.setStackInSlot(0, new ItemStack(Items.DIRT, 12));
        source.setStackInSlot(1, new ItemStack(Items.STONE, 12));
        source.setStackInSlot(2, new ItemStack(Items.STONE, 12));
        var target = new ItemStackHandler(3);
        target.setStackInSlot(2, new ItemStack(Items.STONE, 60));
        assertEquals(4, RobotArmCoverRuntime.move(owned(source), target, configuration(2)));
        assertEquals(12, source.getStackInSlot(0).getCount());
        assertEquals(8, source.getStackInSlot(1).getCount());
        assertEquals(12, source.getStackInSlot(2).getCount());
        assertTrue(target.getStackInSlot(0).isEmpty());
        assertEquals(0, RobotArmCoverRuntime.move(owned(source), target, configuration(2)));
    }

    @Test void directionDoesNotChangeTheSelectionOnAlreadyResolvedSourceAndTarget() {
        for (boolean outward : new boolean[] {false, true}) {
            var source = new ItemStackHandler(2);
            source.setStackInSlot(1, new ItemStack(Items.DIAMOND, 7));
            var target = new ItemStackHandler(2);
            assertEquals(7, RobotArmCoverRuntime.move(owned(source), target,
                new Configuration((short) -2, outward)));
            assertEquals(7, target.getStackInSlot(0).getCount());
        }
    }

    @Test void outOfRangeRawSelectionsAreNoOpsRatherThanClampedOrMapped() {
        for (int selection : new int[] {-3, Short.MIN_VALUE, 2, Short.MAX_VALUE}) {
            var source = inventory(2, new ItemStack(Items.STONE, 12));
            var target = new ItemStackHandler(2);
            assertEquals(0, RobotArmCoverRuntime.move(owned(source), target, configuration(selection)));
            assertEquals(12, source.getStackInSlot(0).getCount());
            assertTrue(target.getStackInSlot(0).isEmpty());
            assertTrue(target.getStackInSlot(1).isEmpty());
        }
    }

    @Test void transferLimitItemLimitAndDestinationSlotLimitAllApply() {
        var oversized = inventory(1, new ItemStack(Items.STONE, 100));
        var roomy = new ItemStackHandler(1) {
            @Override public int getSlotLimit(int slot) { return 1000; }
        };
        assertEquals(64, RobotArmCoverRuntime.move(owned(oversized), roomy, configuration(-1)));
        assertEquals(36, oversized.getStackInSlot(0).getCount());
        var pearls = inventory(1, new ItemStack(Items.ENDER_PEARL, 16));
        assertEquals(16, RobotArmCoverRuntime.move(owned(pearls), new ItemStackHandler(1), configuration(0)));
        var sword = inventory(1, new ItemStack(Items.IRON_SWORD));
        assertEquals(1, RobotArmCoverRuntime.move(owned(sword), new ItemStackHandler(1), configuration(-1)));
        var limited = new ItemStackHandler(1) {
            @Override public int getSlotLimit(int slot) { return 3; }
        };
        assertEquals(3, RobotArmCoverRuntime.move(owned(oversized), limited, configuration(0)));
    }

    @Test void fullComponentsArePreservedAndNeverMergedWithPlainStacks() {
        var named = named(12);
        var raw = inventory(1, named.copy());
        var incompatible = inventory(1, new ItemStack(Items.DIAMOND, 12));
        assertEquals(0, RobotArmCoverRuntime.move(owned(raw), incompatible, configuration(-1)));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        var differentData = named.copy();
        var other = new CompoundTag();
        other.putString("owner", "different payload, same display name");
        differentData.set(DataComponents.CUSTOM_DATA, CustomData.of(other));
        assertEquals(0, RobotArmCoverRuntime.move(owned(raw), inventory(1, differentData), configuration(-1)));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        for (int accepted : new int[] {0, 3, 12}) {
            raw.setStackInSlot(0, named.copy());
            var target = shortTarget(accepted);
            assertEquals(accepted, RobotArmCoverRuntime.move(owned(raw), target, configuration(-1)));
            assertEquals(12 - accepted, raw.getStackInSlot(0).getCount());
            assertEquals(12, raw.getStackInSlot(0).getCount() + target.getStackInSlot(0).getCount());
            if (accepted < 12) assertTrue(ItemStack.isSameItemSameComponents(named, raw.getStackInSlot(0)));
            if (accepted > 0) assertTrue(ItemStack.isSameItemSameComponents(named, target.getStackInSlot(0)));
        }
    }

    @Test void shortExtractionAndExceptionBeforeCommitRestoreTheExactSource() {
        var raw = new ItemStackHandler(1) {
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return super.extractItem(slot, simulate ? amount : Math.min(2, amount), simulate);
            }
        };
        raw.setStackInSlot(0, named(12));
        assertEquals(0, RobotArmCoverRuntime.move(owned(raw), new ItemStackHandler(1), configuration(-1)));
        assertEquals(12, raw.getStackInSlot(0).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(named(12), raw.getStackInSlot(0)));
        var normal = inventory(1, named(12));
        var failing = new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!simulate) throw new IllegalStateException("before destination commit");
                return ItemStack.EMPTY;
            }
        };
        assertThrows(IllegalStateException.class,
            () -> RobotArmCoverRuntime.move(owned(normal), failing, configuration(0)));
        assertEquals(12, normal.getStackInSlot(0).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(named(12), normal.getStackInSlot(0)));
    }

    static Configuration configuration(int selection) { return new Configuration((short) selection, true); }
    static ItemStack named(int count) {
        var stack = new ItemStack(Items.DIAMOND, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("robot arm components"));
        var payload = new CompoundTag();
        payload.putString("owner", "robot arm payload");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(payload));
        return stack;
    }
    static ItemStackHandler inventory(int slots, ItemStack stack) {
        var inventory = new ItemStackHandler(slots);
        inventory.setStackInSlot(0, stack);
        return inventory;
    }
    static IItemHandler owned(ItemStackHandler inventory) {
        return ConveyorCoverHosts.ownedSource(inventory, (slot, stack) -> inventory.insertItem(slot, stack, false));
    }
    static ItemStackHandler shortTarget(int acceptedCount) {
        return new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) return ItemStack.EMPTY;
                int accepted = Math.min(acceptedCount, stack.getCount());
                if (accepted > 0) super.insertItem(slot, stack.copyWithCount(accepted), false);
                return stack.copyWithCount(stack.getCount() - accepted);
            }
        };
    }
}
