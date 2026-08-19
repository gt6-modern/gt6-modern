// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class CrusherInventoryTest {
    private static final MaterialFormStack COPPER_INPUT =
        StarterProcessingRecipes.COPPER_ORE.input();

    @Test
    void automationViewsEnforceTopInputAndBottomOutputRules() {
        CrusherInventory inventory = inventory(new AtomicInteger());
        ItemStack validInput = new ItemStack(Items.COPPER_ORE, 3);

        assertTrue(inventory.inputView().insertItem(0, validInput, false).isEmpty());
        assertTrue(inventory.inputView().extractItem(0, 1, false).isEmpty());
        assertEquals(3, inventory.getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());

        assertEquals(
            Items.STICK,
            inventory.inputView().insertItem(0, new ItemStack(Items.STICK), false).getItem()
        );
        assertEquals(
            Items.RAW_COPPER,
            inventory.outputView().insertItem(
                0,
                new ItemStack(Items.RAW_COPPER),
                false
            ).getItem()
        );
    }

    @Test
    void outputCanBeCommittedInternallyAndExtractedExternally() {
        AtomicInteger changes = new AtomicInteger();
        CrusherInventory inventory = inventory(changes);
        inventory.insertOutputExact(new ItemStack(Items.RAW_COPPER, 2));

        ItemStack extracted = inventory.outputView().extractItem(0, 1, false);

        assertEquals(Items.RAW_COPPER, extracted.getItem());
        assertEquals(1, extracted.getCount());
        assertEquals(1, inventory.getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(2, changes.get());
    }

    @Test
    void exposesACountedSemanticInputSnapshot() {
        CrusherInventory inventory = inventory(new AtomicInteger());
        inventory.inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 4), false);

        assertEquals(
            new MaterialFormStack(COPPER_INPUT.variant(), 4),
            inventory.semanticInput().orElseThrow()
        );
    }

    @Test
    void outputCapacityPreflightRejectsWrongOrOverflowingStacks() {
        CrusherInventory inventory = inventory(new AtomicInteger());
        inventory.insertOutputExact(new ItemStack(Items.RAW_COPPER, 63));

        assertTrue(inventory.canAcceptOutput(new ItemStack(Items.RAW_COPPER, 1)));
        assertFalse(inventory.canAcceptOutput(new ItemStack(Items.RAW_COPPER, 2)));
        assertFalse(inventory.canAcceptOutput(new ItemStack(Items.RAW_IRON, 1)));
    }

    static CrusherInventory inventory(AtomicInteger changes) {
        return new CrusherInventory(
            stack -> stack.is(Items.COPPER_ORE)
                ? Optional.of(new MaterialFormStack(COPPER_INPUT.variant(), stack.getCount()))
                : Optional.empty(),
            changes::incrementAndGet
        );
    }
}
