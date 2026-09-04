// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class CrusherProcessorTest {
    private static final RecipeIndex RECIPES = new RecipeIndex(StarterProcessingRecipes.all());

    @Test
    void everyCrusherRecipeRunsInputToProgressToExactOutput() {
        for (ProcessingRecipe recipe : StarterProcessingRecipes.all().stream()
            .filter(candidate -> candidate.recipeMapId().equals(StarterRecipeMaps.CRUSHER))
            .filter(CrusherStorageAdapter::supports)
            .toList()) {
            CrusherBlockEntity crusher = crusherFor(recipe.input().variant());
            crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

            for (long tick = 1; tick < recipe.durationTicks(); tick++) {
                crusher.tickProcessing(RECIPES, 16);
                assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
            }
            assertEquals(ProcessingPhase.PROCESSING, crusher.processingState().phase());
            assertEquals(recipe.durationTicks() - 1, crusher.processingState().progressTicks());

            crusher.tickProcessing(RECIPES, 16);

            assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
            assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
            ItemStack output = crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT);
            assertTrue(output.is(Items.COBBLESTONE));
            assertEquals(recipe.outputs().getFirst().itemCount(), output.getCount());
        }
    }

    @Test
    void multiOutputCrusherRecipeRemainsForSharedRuntimeButLegacyShellDoesNotConsumeIt() {
        ProcessingRecipe recipe = StarterProcessingRecipes.GOLD_ORE;
        CrusherBlockEntity crusher = crusherFor(recipe.input().variant());
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

        crusher.tickProcessing(RECIPES, 16);

        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
    }

    @Test
    void insufficientKineticPowerRetainsMatchedInput() {
        CrusherBlockEntity crusher = crusherFor(StarterProcessingRecipes.COPPER_ORE.input().variant());
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

        crusher.tickProcessing(RECIPES, 15);

        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void validButUnmatchedInputRemainsIdleAndUnconsumed() {
        MaterialFormVariant unmatched = new MaterialFormVariant(
            StarterMaterials.COPPER,
            StarterMaterialForms.DUST
        );
        CrusherBlockEntity crusher = crusherFor(unmatched);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

        crusher.tickProcessing(RECIPES, 16);

        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    private static CrusherBlockEntity crusherFor(MaterialFormVariant inputVariant) {
        return new CrusherBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            stack -> stack.is(Items.STONE)
                ? Optional.of(new MaterialFormStack(inputVariant, stack.getCount()))
                : Optional.empty(),
            output -> new ItemStack(Items.COBBLESTONE, Math.toIntExact(output.itemCount()))
        );
    }
}
