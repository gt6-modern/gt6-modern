// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodPostFluidMaterialRuleCatalog} (zero test references): the direct
 * Food L656-737 rules with solid outputs or reusable material inputs. */
class FoodPostFluidMaterialRuleCatalogTest {
    private static UniversalProcessingRecipe at(String marker) {
        return FoodPostFluidMaterialRuleCatalog.all().stream()
                .filter(recipe -> recipe.id().value().path().contains(marker))
                .findFirst().orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void everyRowKeepsAnInputAndAnOutput() {
        List<UniversalProcessingRecipe> recipes = FoodPostFluidMaterialRuleCatalog.all();
        assertFalse(recipes.isEmpty());
        for (UniversalProcessingRecipe recipe : recipes) {
            assertFalse(recipe.recipeMapId().value().path().isBlank());
            assertTrue(!recipe.itemInputs().isEmpty() || !recipe.fluidInputs().isEmpty(),
                    "no input: " + recipe.id().value().path());
            assertTrue(!recipe.itemOutputs().isEmpty() || !recipe.fluidOutputs().isEmpty(),
                    "no output: " + recipe.id().value().path());
            assertEquals(recipe.itemOutputs().size(), recipe.outputChances().size());
            for (int chance : recipe.outputChances()) assertEquals(10000, chance);
            assertTrue(recipe.durationTicks() > 0, recipe.id().value().path());
        }
    }

    @Test
    void maplesapDryingRowIsPinned() {
        UniversalProcessingRecipe drying = at("f05_food_l656");
        assertEquals(StarterRecipeMaps.DRYING, drying.recipeMapId());
        assertEquals(200L, drying.durationTicks());
        assertEquals(16L, drying.energy().unitsPerTick());
        assertEquals(1, drying.itemOutputs().size(), "one sugar dust output");
        var expectedDust = FoodMaterialItems.resolve(MaterialId.gt6Modern("sugar"), "dust", 1).orElseThrow();
        assertEquals(expectedDust.itemId(), drying.itemOutputs().get(0).itemId());
        assertEquals(expectedDust.components(), drying.itemOutputs().get(0).components());
        assertEquals(1L, drying.itemOutputs().get(0).itemCount());
        assertEquals(1, drying.fluidInputs().size());
        assertEquals(FluidId.gt6Modern("maplesap"), drying.fluidInputs().get(0).fluidId());
        assertEquals(250L, drying.fluidInputs().get(0).amountMb());
        assertEquals(1, drying.fluidOutputs().size());
        assertEquals(FluidId.gt6Modern("distilled_water"), drying.fluidOutputs().get(0).fluidId());
        assertEquals(100L, drying.fluidOutputs().get(0).amountMb());
    }

    @Test
    void idsAreUniqueAndSourcesCoverEveryRecipe() {
        Set<RecipeId> ids = new HashSet<>();
        for (UniversalProcessingRecipe recipe : FoodPostFluidMaterialRuleCatalog.all()) {
            assertTrue(ids.add(recipe.id()), "duplicate id " + recipe.id().value().path());
        }
        assertEquals(ids, FoodPostFluidMaterialRuleCatalog.sources().keySet());
        assertThrows(UnsupportedOperationException.class,
                () -> FoodPostFluidMaterialRuleCatalog.all().clear());
    }
}
