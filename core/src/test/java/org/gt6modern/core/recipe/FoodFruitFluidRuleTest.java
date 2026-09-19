// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class FoodFruitFluidRuleTest {
    @Test
    void fruitClassificationExpandsSmoothieForJuiceWithoutALiteralSpecialRecipe() {
        // Food L827-828 global FRUIT_JUICE replay. Hellderberry has no earlier
        // literal smoothie recipe and must be discovered from its fluid class.
        var inputs = List.of(new FluidVolume(FluidId.gt6Modern("ice"), 125),
            new FluidVolume(FluidId.gt6Modern("hellderberryjuice"), 125));
        var match = new FluidRecipeIndex(StarterFluidProcessingRecipes.all()).find(
            StarterRecipeMaps.MIXER, 0, inputs, StarterEnergyTypes.ELECTRICITY, 16);
        assertTrue(match.isPresent(), "FRUIT_JUICE rule did not reach the production fluid index");
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("fruitsmoothie"), 250)),
            match.orElseThrow().fluidOutputs());
        assertEquals(16, match.orElseThrow().durationTicks());
    }
}
