// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.B02BasicCircuitRecipes;
import org.junit.jupiter.api.Test;

class B02GoodCircuitRecipesTest {
    @Test void goodCircuitHasPinnedPaidPartBoardAndTinSteps() {
        var chip = get("source_609/copper", 30102);
        assertEquals(StarterRecipeMaps.PRESS, chip.recipeMapId());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), chip.energy());
        assertEquals(16, chip.durationTicks());
        assertEquals(List.of(
            new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("copper"), "wire_fine"),
            new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("red_alloy"), "wire_fine"),
            new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("redstone_alloy"), "plate_gem_tiny")),
            chip.itemInputs().stream().map(RecipeIngredient::selector).toList());
        assertEquals(List.of(1L, 1L, 1L), chip.itemInputs().stream().map(RecipeIngredient::itemCount).toList());
        var board = get("source_675", 30202);
        assertEquals(StarterRecipeMaps.PRESS, board.recipeMapId());
        assertEquals(64, board.durationTicks());
        assertEquals(chip.energy(), board.energy());
        assertEquals(List.of(1L, 4L), board.itemInputs().stream().map(RecipeIngredient::itemCount).toList());
        var bath = get("source_724", 30302);
        assertEquals(StarterRecipeMaps.BATH, bath.recipeMapId());
        assertEquals(64, bath.durationTicks());
        assertEquals(0, bath.energy().unitsPerTick());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("molten_tin"), 72)), bath.fluidInputs());
    }

    private static UniversalProcessingRecipe get(String source, int output) {
        var recipe = B02BasicCircuitRecipes.all().stream()
            .filter(r -> r.id().equals(RecipeId.gt6Modern("b02/basic_circuit/" + source))).findFirst().orElseThrow();
        assertEquals(1, recipe.itemOutputs().size());
        assertEquals("gt6modern:standalone_multi_item_technological_" + output,
            recipe.itemOutputs().getFirst().itemId().toString());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        return recipe;
    }
}
