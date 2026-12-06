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
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodFluidRuleCatalog} (zero test references): the Food source
 * fluid-family loops over actual registered fluid identities. */
class FoodFluidRuleCatalogTest {
    private static FluidProcessingRecipe at(String marker) {
        return FoodFluidRuleCatalog.all().stream()
                .filter(recipe -> recipe.id().value().path().contains(marker))
                .findFirst().orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void fourWatersDriveTheInjectionPair() {
        assertEquals(List.of(FluidId.parse("minecraft:water"), FluidId.gt6Modern("potion_mineralwater"),
                FluidId.gt6Modern("distilled_water"), FluidId.gt6Modern("spectral_dew")),
                FoodFluidRuleCatalog.waters());
        FluidProcessingRecipe soda = at("f05_food_l601_minecraft_water");
        assertEquals(StarterRecipeMaps.INJECTOR, soda.recipeMapId());
        assertEquals(2, soda.fluidInputs().size());
        assertEquals(FluidId.parse("minecraft:water"), soda.fluidInputs().get(0).fluidId());
        assertEquals(250L, soda.fluidInputs().get(0).amountMb());
        assertEquals(FluidId.gt6Modern("carbon_dioxide"), soda.fluidInputs().get(1).fluidId());
        assertEquals(FluidId.gt6Modern("soda"), soda.fluidOutputs().get(0).fluidId());
        assertEquals(250L, soda.fluidOutputs().get(0).amountMb());
        assertEquals(16L, soda.durationTicks());
        assertEquals(16L, soda.requiredEnergy().unitsPerTick());
    }

    @Test
    void mineralSodaRowAlwaysUsesMineralWater() {
        FluidProcessingRecipe mineral = at("f05_food_l603_minecraft_water");
        assertEquals(FluidId.gt6Modern("potion_mineralwater"), mineral.fluidInputs().get(0).fluidId());
        assertEquals(FluidId.gt6Modern("mineralsoda"), mineral.fluidOutputs().get(0).fluidId());
        assertEquals(16L, mineral.durationTicks());
    }

    @Test
    void maplesapDistilleryIsPinned() {
        FluidProcessingRecipe syrup = at("f05_food_l567_maplesap");
        assertEquals(StarterRecipeMaps.DISTILLERY, syrup.recipeMapId());
        assertEquals(1, syrup.fluidInputs().size());
        assertEquals(FluidId.gt6Modern("maplesap"), syrup.fluidInputs().get(0).fluidId());
        assertEquals(125L, syrup.fluidInputs().get(0).amountMb());
        assertEquals(2, syrup.fluidOutputs().size());
        assertEquals(FluidId.gt6Modern("maplesyrup"), syrup.fluidOutputs().get(0).fluidId());
        assertEquals(FluidId.gt6Modern("distilled_water"), syrup.fluidOutputs().get(1).fluidId());
        assertEquals(80L, syrup.durationTicks());
    }

    @Test
    void idsAreUniqueSourcesCoverAndTheListIsImmutable() {
        List<FluidProcessingRecipe> recipes = FoodFluidRuleCatalog.all();
        assertFalse(recipes.isEmpty());
        Set<RecipeId> ids = new HashSet<>();
        for (FluidProcessingRecipe recipe : recipes) {
            assertTrue(ids.add(recipe.id()), "duplicate id " + recipe.id().value().path());
            assertTrue(!recipe.fluidInputs().isEmpty(), recipe.id().value().path());
            assertTrue(!recipe.fluidOutputs().isEmpty(), recipe.id().value().path());
        }
        assertEquals(ids, FoodFluidRuleCatalog.sources().keySet());
        assertThrows(UnsupportedOperationException.class, FoodFluidRuleCatalog.all()::clear);
    }
}
