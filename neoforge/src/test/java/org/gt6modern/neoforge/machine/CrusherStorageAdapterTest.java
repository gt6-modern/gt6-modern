// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.machine.ProcessingTickResult;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class CrusherStorageAdapterTest {
    private static final ProcessingRecipe COPPER = StarterProcessingRecipes.COPPER_ORE;

    @Test
    void startTransactionConsumesInputExactlyOnce() {
        CrusherInventory inventory = CrusherInventoryTest.inventory(new AtomicInteger());
        CrusherStorageAdapter storage = storage(inventory);
        ProcessingStateMachine machine = new ProcessingStateMachine();
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 2), false);

        assertTrue(storage.tryStart(machine, COPPER));
        assertTrue(inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
        assertEquals(COPPER.durationTicks() * 2, machine.state().durationTicks());
        assertFalse(storage.tryStart(machine, COPPER));
        assertTrue(inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
    }

    @Test
    void blockedCompletionCannotLoseOrDuplicateOutput() {
        CrusherInventory inventory = CrusherInventoryTest.inventory(new AtomicInteger());
        CrusherStorageAdapter storage = storage(inventory);
        ProcessingStateMachine machine = new ProcessingStateMachine();
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE), false);
        inventory.insertOutputExact(new ItemStack(Items.RAW_COPPER, 64));
        assertFalse(storage.tryStart(machine, COPPER));

        inventory.outputView().extractItem(0, 64, false);
        assertTrue(storage.tryStart(machine, COPPER));
        inventory.insertOutputExact(new ItemStack(Items.RAW_COPPER, 63));

        ProcessingTickResult result = null;
        for (long tick = 0; tick < COPPER.durationTicks(); tick++) {
            result = storage.tick(machine, true);
        }
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, result.event());
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, machine.state().phase());
        assertEquals(63, inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());

        inventory.outputView().extractItem(0, 63, false);
        assertEquals(ProcessingTickEvent.COMPLETED, storage.tick(machine, true).event());
        assertEquals(2, inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(ProcessingTickEvent.IDLE, storage.tick(machine, true).event());
        assertEquals(2, inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void tierOneSelectsZeroThroughFourAndNeverFive() {
        for (int inputs = 1; inputs <= 5; inputs++) {
            CrusherInventory inventory = CrusherInventoryTest.inventory(new AtomicInteger());
            CrusherStorageAdapter storage = storage(inventory);
            ProcessingStateMachine machine = new ProcessingStateMachine();
            inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, inputs), false);
            assertTrue(storage.tryStart(machine, COPPER));
            int selected = Math.min(inputs, 4);
            assertEquals(COPPER.durationTicks() * selected, machine.state().durationTicks());
            assertEquals(2L * selected, machine.state().pendingOutputs().getFirst().itemCount());
            assertEquals(inputs - selected, inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        }
        CrusherInventory blocked = CrusherInventoryTest.inventory(new AtomicInteger());
        blocked.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE), false);
        blocked.insertOutputExact(new ItemStack(Items.RAW_COPPER, 63));
        assertFalse(storage(blocked).tryStart(new ProcessingStateMachine(), COPPER));
        assertEquals(1, blocked.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void tierOneFallsBackToLargestBatchThatFitsExistingOutputCapacity() {
        CrusherInventory inventory = CrusherInventoryTest.inventory(new AtomicInteger());
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 5), false);
        inventory.insertOutputExact(new ItemStack(Items.RAW_COPPER, 58));
        ProcessingStateMachine machine = new ProcessingStateMachine();

        assertTrue(storage(inventory).tryStart(machine, COPPER));
        assertEquals(COPPER.durationTicks() * 3, machine.state().durationTicks());
        assertEquals(6, machine.state().pendingOutputs().getFirst().itemCount());
        assertEquals(2, inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void outputScalingOverflowFailsBeforeInputConsumption() {
        CrusherInventory inventory = CrusherInventoryTest.inventory(new AtomicInteger());
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 2), false);
        ProcessingRecipe overflowing = new ProcessingRecipe(
            COPPER.id(), COPPER.recipeMapId(), COPPER.input(),
            java.util.List.of(new org.gt6modern.core.form.MaterialFormStack(
                COPPER.outputs().getFirst().variant(), Long.MAX_VALUE
            )), COPPER.durationTicks(), COPPER.requiredPower()
        );
        assertThrows(ArithmeticException.class, () -> storage(inventory).tryStart(
            new ProcessingStateMachine(), overflowing
        ));
        assertEquals(2, inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        assertTrue(inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
    }

    @Test
    void generalizedMultiOutputRecipeIsRejectedWithoutConsumingInput() {
        ProcessingRecipe gold = StarterProcessingRecipes.GOLD_ORE;
        CrusherInventory inventory = new CrusherInventory(
            stack -> stack.is(Items.GOLD_ORE)
                ? Optional.of(new MaterialFormStack(gold.input().variant(), stack.getCount()))
                : Optional.empty(),
            () -> { }
        );
        inventory.inputView().insertItem(0, new ItemStack(Items.GOLD_ORE), false);
        ProcessingStateMachine machine = new ProcessingStateMachine();

        assertFalse(storage(inventory).tryStart(machine, gold));

        assertEquals(ProcessingPhase.IDLE, machine.state().phase());
        assertEquals(1, inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        assertTrue(inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
    }

    private static CrusherStorageAdapter storage(CrusherInventory inventory) {
        return new CrusherStorageAdapter(
            inventory,
            output -> new ItemStack(Items.RAW_COPPER, Math.toIntExact(output.itemCount()))
        );
    }
}
