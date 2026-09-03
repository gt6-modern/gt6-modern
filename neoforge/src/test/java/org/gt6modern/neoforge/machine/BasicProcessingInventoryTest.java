// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class BasicProcessingInventoryTest {
    private static final MaterialFormVariant COPPER =
        StarterProcessingRecipes.COPPER_ORE.input().variant();
    private static final MaterialFormVariant IRON =
        StarterProcessingRecipes.IRON_ORE.input().variant();
    private static final MaterialFormVariant TIN =
        StarterProcessingRecipes.TIN_ORE.input().variant();

    @Test
    void consumesAcrossInputSlotsButLeavesTemplateStacksUntouched() {
        BasicProcessingInventory inventory = inventory();
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 2), false);
        inventory.inputView().insertItem(1, new ItemStack(Items.COPPER_ORE, 3), false);
        inventory.inputView().insertItem(2, new ItemStack(Items.IRON_ORE, 2), false);
        inventory.inputView().insertItem(3, new ItemStack(Items.GOLD_ORE), false);

        inventory.consumeInputsExact(List.of(stack(COPPER, 4), stack(IRON, 2)));

        assertTrue(inventory.getStackInSlot(0).isEmpty());
        assertEquals(1, inventory.getStackInSlot(1).getCount());
        assertTrue(inventory.getStackInSlot(2).isEmpty());
        assertEquals(1, inventory.getStackInSlot(3).getCount(), "template remains present");
    }

    @Test
    void splitsLargeOutputsAndMergesExistingStacksAtomically() {
        BasicProcessingInventory inventory = inventory();
        inventory.setStackInSlot(
            BasicProcessingInventory.OUTPUT_START,
            new ItemStack(Items.RAW_COPPER, 63)
        );

        assertTrue(inventory.outputsFit(List.of(stack(COPPER, 66))));
        inventory.insertOutputsExact(List.of(stack(COPPER, 66)));

        assertEquals(64, inventory.getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
        assertEquals(64, inventory.getStackInSlot(BasicProcessingInventory.OUTPUT_START + 1).getCount());
        assertEquals(1, inventory.getStackInSlot(BasicProcessingInventory.OUTPUT_START + 2).getCount());
    }

    @Test
    void failedOutputPreflightChangesNoSlot() {
        BasicProcessingInventory inventory = inventory();
        for (int slot = BasicProcessingInventory.OUTPUT_START;
             slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.STICK, 64));
        }
        assertThrows(IllegalStateException.class,
            () -> inventory.insertOutputsExact(List.of(stack(COPPER, 1))));

        for (int slot = BasicProcessingInventory.OUTPUT_START;
             slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            assertEquals(Items.STICK, inventory.getStackInSlot(slot).getItem());
            assertEquals(64, inventory.getStackInSlot(slot).getCount());
        }
    }

    @Test
    void automationCannotExtractInputsOrInsertOutputs() {
        BasicProcessingInventory inventory = inventory();
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 2), false);

        assertTrue(inventory.inputView().extractItem(0, 1, false).isEmpty());
        ItemStack refused = inventory.outputView().insertItem(
            0, new ItemStack(Items.RAW_COPPER), false
        );
        assertEquals(1, refused.getCount());
        assertEquals(2, inventory.getStackInSlot(0).getCount());
        assertTrue(inventory.getStackInSlot(BasicProcessingInventory.OUTPUT_START).isEmpty());
    }

    private static BasicProcessingInventory inventory() {
        return new BasicProcessingInventory(
            BasicProcessingInventoryTest::toCore,
            BasicProcessingInventoryTest::toPlatform,
            new AtomicInteger()::incrementAndGet
        );
    }

    private static Optional<MaterialFormStack> toCore(ItemStack stack) {
        if (stack.is(Items.COPPER_ORE) || stack.is(Items.RAW_COPPER)) {
            return Optional.of(stack(COPPER, stack.getCount()));
        }
        if (stack.is(Items.IRON_ORE)) {
            return Optional.of(stack(IRON, stack.getCount()));
        }
        if (stack.is(Items.GOLD_ORE)) {
            return Optional.of(stack(TIN, stack.getCount()));
        }
        return Optional.empty();
    }

    private static ItemStack toPlatform(MaterialFormStack stack) {
        if (!stack.variant().equals(COPPER)) {
            throw new IllegalArgumentException("Unsupported test output");
        }
        return new ItemStack(Items.RAW_COPPER, Math.toIntExact(stack.itemCount()));
    }

    private static MaterialFormStack stack(MaterialFormVariant variant, long count) {
        return new MaterialFormStack(variant, count);
    }
}
