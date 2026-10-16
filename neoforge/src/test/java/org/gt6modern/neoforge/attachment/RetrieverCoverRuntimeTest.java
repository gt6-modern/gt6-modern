// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.RetrieverCoverProfile;
import org.gt6modern.neoforge.machine.FilterItemIdentities;
import org.junit.jupiter.api.Test;

class RetrieverCoverRuntimeTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void noSampleBothModesAreAllPassAndStopAtFirstSuccessfulPhysicalPair() {
        for (boolean inverted : new boolean[] {false, true}) {
            var source = inventory(2, new ItemStack(Items.STONE, 64));
            source.setStackInSlot(1, new ItemStack(Items.DIRT, 8));
            var target = inventory(2, new ItemStack(Items.STONE, 63));
            assertEquals(1, move(source, target, new RetrieverCoverProfile.Configuration(null, inverted)));
            assertEquals(63, source.getStackInSlot(0).getCount());
            assertEquals(8, source.getStackInSlot(1).getCount());
            assertTrue(target.getStackInSlot(1).isEmpty());
        }
    }
    @Test void filterIgnoresOptionalDataButPreservesTransferredComponentsAndInvertsOnlyConfiguredMatch() {
        var sample = new ItemStack(Items.DIAMOND);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("sample"));
        var actual = new ItemStack(Items.DIAMOND, 17);
        actual.set(DataComponents.CUSTOM_NAME, Component.literal("actual"));
        var config = new RetrieverCoverProfile.Configuration(FilterItemIdentities.metadataOnly(sample, REGISTRIES).orElseThrow(), false);
        var source = inventory(2, new ItemStack(Items.DIRT, 3)); source.setStackInSlot(1, actual);
        var target = new ItemStackHandler(1);
        assertEquals(17, move(source, target, config));
        assertEquals(actual.getComponentsPatch(), target.getStackInSlot(0).getComponentsPatch());
        assertEquals(3, source.getStackInSlot(0).getCount());
        assertEquals(3, move(source, new ItemStackHandler(1), config.screwdriver()));
    }
    @Test void singleStackItemAndSlotLimitsDoNotBroadenIntoMultiSlotFill() {
        var unlimited = new ItemStackHandler(1) { @Override public int getSlotLimit(int slot) { return 100000; } };
        var source = inventory(1, new ItemStack(Items.STONE, 100));
        assertEquals(64, move(source, unlimited, RetrieverCoverProfile.Configuration.empty()));
        assertEquals(36, source.getStackInSlot(0).getCount());
        for (var item : new net.minecraft.world.item.Item[] {Items.ENDER_PEARL, Items.IRON_SWORD}) {
            var stack = new ItemStack(item, new ItemStack(item).getMaxStackSize());
            assertEquals(stack.getCount(), move(inventory(1, stack), new ItemStackHandler(2), RetrieverCoverProfile.Configuration.empty()));
        }
        var three = new ItemStackHandler(1) { @Override public int getSlotLimit(int slot) { return 3; } };
        assertEquals(3, move(source, three, RetrieverCoverProfile.Configuration.empty()));
    }
    @Test void shortActualAcceptanceRestoresExactOriginalSourceSlotAndComponents() {
        var named = new ItemStack(Items.DIAMOND, 12); named.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));
        var source = inventory(2, new ItemStack(Items.STONE, 64)); source.setStackInSlot(1, named);
        var config = new RetrieverCoverProfile.Configuration(FilterItemIdentities.metadataOnly(named, REGISTRIES).orElseThrow(), false);
        var target = new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) return ItemStack.EMPTY;
                var remainder = super.insertItem(slot, stack.copyWithCount(2), false);
                return stack.copyWithCount(stack.getCount() - (2 - remainder.getCount()));
            }
        };
        assertEquals(2, move(source, target, config));
        assertEquals(10, source.getStackInSlot(1).getCount());
        assertEquals(named.getComponentsPatch(), source.getStackInSlot(1).getComponentsPatch());
        assertEquals(64, source.getStackInSlot(0).getCount());
        assertEquals(2, target.getStackInSlot(0).getCount());
    }
    @Test void fullTargetAndPhysicalExtractionDenialChargeNoTransfer() {
        var source = inventory(1, new ItemStack(Items.STONE, 7));
        var full = inventory(1, new ItemStack(Items.DIRT, 64));
        assertEquals(0, move(source, full, RetrieverCoverProfile.Configuration.empty()));
        var deny = new ItemStackHandler(1) {
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        };
        deny.setStackInSlot(0, new ItemStack(Items.STONE, 7));
        assertEquals(0, move(deny, new ItemStackHandler(1), RetrieverCoverProfile.Configuration.empty()));
        assertEquals(7, source.getStackInSlot(0).getCount()); assertEquals(7, deny.getStackInSlot(0).getCount());
    }
    @Test void destinationFailureBeforeAcceptanceReturnsTheExactOwnedSourcePayload() {
        var named = new ItemStack(Items.DIAMOND, 19); named.set(DataComponents.CUSTOM_NAME, Component.literal("rollback"));
        var source = inventory(2, new ItemStack(Items.DIRT, 64)); source.setStackInSlot(1, named);
        var config = new RetrieverCoverProfile.Configuration(FilterItemIdentities.metadataOnly(named, REGISTRIES).orElseThrow(), false);
        var target = new ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) return ItemStack.EMPTY;
                throw new IllegalStateException("no mutation before failure");
            }
        };
        assertThrows(IllegalStateException.class, () -> move(source, target, config));
        assertTrue(ItemStack.matches(named, source.getStackInSlot(1)));
        assertEquals(64, source.getStackInSlot(0).getCount());
        assertTrue(target.getStackInSlot(0).isEmpty());
    }

    private static int move(ItemStackHandler source, IItemHandler target, RetrieverCoverProfile.Configuration config) {
        return RetrieverCoverRuntime.move(ConveyorCoverHosts.ownedSource(source,
            (slot, stack) -> source.insertItem(slot, stack, false)), target, config, REGISTRIES);
    }
    private static ItemStackHandler inventory(int size, ItemStack stack) {
        var result = new ItemStackHandler(size); result.setStackInSlot(0, stack.copy()); return result;
    }
}
