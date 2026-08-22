// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

/**
 * T127F batch C: locks the reviewed ore→crushed→dust Crusher slice end to end.
 *
 * <p>Provenance: the four recipes are the T120-reviewed hand expansion of the legacy
 * {@code RecipeMapHandlerCrushing} dynamic handler (Loader_Recipes_Handlers.java L77;
 * handler body L78–137). Durations follow {@code 128 * outputStack * max(1, toolQuality+1)}
 * ticks at 16 EUt interpreted through the Crusher's KU/RU machine binding; iron has no
 * crushed target and falls through to dust. Values are regenerated unchanged by
 * {@code migration/reviewed/batch-002-ore-processing.json} through
 * {@code GeneratedReviewedProcessingRecipes}.</p>
 */
class OreProcessingRecipeChainTest {
    private static final MachineCatalog CATALOG = MachineCatalog.loadDefault();

    @Test
    void oreToCrushedRatioDurationAndPowerAreLockedPerMaterial() {
        assertCrusherSlice("crusher/copper_ore", "copper", "crushed", 128);
        assertCrusherSlice("crusher/gold_ore", "gold", "crushed", 384);
        // Iron has no crushed target form in the reviewed slice: ore falls through to dust.
        assertCrusherSlice("crusher/iron_ore", "iron", "dust", 384);
        assertCrusherSlice("crusher/tin_ore", "tin", "crushed", 128);
    }

    @Test
    void everyCrusherOutputIsGuaranteedLegacyChanceSemantics() {
        for (ProcessingRecipe recipe : StarterProcessingRecipes.all()) {
            assertFalse(recipe.hasChanceOutputs(), recipe.id().toString());
            for (int index = 0; index < recipe.outputs().size(); index++) {
                assertEquals(
                    ProcessingRecipe.FULL_CHANCE,
                    recipe.outputChanceBasisPoints(index),
                    recipe.id().toString()
                );
            }
        }
    }

    @Test
    void crusherEnergyFamilyBindsToTheMachineCatalogKuRuJoin() {
        for (ProcessingRecipe recipe : StarterProcessingRecipes.all()) {
            assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
            assertEquals(16, recipe.requiredPower().unitsPerTick());
            assertTrue(
                RecipeEnergyBinding.isEnergyTypeAccepted(CATALOG, recipe),
                recipe.id().toString()
            );
        }
    }

    @Test
    void generatedSliceContainsExactlyTheFourReviewedRecipes() {
        assertEquals(4, StarterProcessingRecipes.all().size());
    }

    private static void assertCrusherSlice(
        String id,
        String material,
        String outputForm,
        long durationTicks
    ) {
        ProcessingRecipe recipe = StarterProcessingRecipes.all().stream()
            .filter(candidate -> candidate.id().equals(RecipeId.gt6Modern(id)))
            .findFirst()
            .orElseThrow();
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals("gt6modern:" + material, recipe.input().variant().materialId().toString());
        assertEquals("gt6modern:ore", recipe.input().variant().formId().toString());
        assertEquals(1, recipe.input().itemCount());
        assertEquals(1, recipe.outputs().size());
        assertEquals("gt6modern:" + material,
            recipe.outputs().getFirst().variant().materialId().toString());
        assertEquals("gt6modern:" + outputForm,
            recipe.outputs().getFirst().variant().formId().toString());
        assertEquals(2, recipe.outputs().getFirst().itemCount());
        assertEquals(durationTicks, recipe.durationTicks());
    }
}
