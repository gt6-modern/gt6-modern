// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class FoodDomainFluidMatchingTest {
    @Test
    void sourceFoodFamiliesReachTheirActualMapWithExactFluidRatios() {
        // Independent literal fixtures from Loader_Recipes_Food.java at 3703e403:
        // juice smoothies, grape fermentation, cream separation, oil heating,
        // cactus drying and rum distillation. Missing domain generation, wrong
        // fluid aliases, wrong ratios, or cross-map placement must fail.
        var fixtures = List.of(
            new Fixture(StarterRecipeMaps.MIXER,
                List.of(fluid("ice", 125), fluid("binnie_juiceapple", 125)),
                fluid("applesmoothie", 250), 16),
            new Fixture(StarterRecipeMaps.FERMENTER,
                List.of(fluid("binnie_juiceredgrape", 50)), fluid("binnie_winered", 25), 64),
            new Fixture(StarterRecipeMaps.CENTRIFUGE,
                List.of(fluid("milk", 50)), fluid("grcmilk_cream", 50), 16),
            new Fixture(StarterRecipeMaps.MELTER,
                List.of(fluid("sunflower_oil", 1)), fluid("hotfryingoil", 1), 1),
            new Fixture(StarterRecipeMaps.SMELTER,
                List.of(fluid("sunflower_oil", 1)), fluid("hotfryingoil", 1), 1),
            new Fixture(StarterRecipeMaps.DRYING,
                List.of(fluid("cactuswater", 200)), fluid("distilled_water", 50), 100),
            new Fixture(StarterRecipeMaps.DISTILLERY,
                List.of(fluid("binnie_rumwhite", 2)), fluid("binnie_rumdark", 1), 16)
        );
        var index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        for (Fixture fixture : fixtures) {
            var energy = fixture.map().equals(StarterRecipeMaps.MIXER)
                ? StarterEnergyTypes.ELECTRICITY
                : fixture.map().equals(StarterRecipeMaps.CENTRIFUGE)
                    ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.HEAT;
            var match = index.find(fixture.map(), 0, fixture.inputs(), energy, 16);
            assertTrue(match.isPresent(), "Food source recipe missing for " + fixture.map());
            var recipe = match.orElseThrow();
            assertEquals(fixture.inputs(), recipe.fluidInputs());
            assertEquals(List.of(fixture.output()), recipe.fluidOutputs());
            assertEquals(fixture.duration(), recipe.durationTicks());
            assertTrue(index.find(fixture.map(), 1, fixture.inputs(), energy, 16).isEmpty());
            assertTrue(index.find(fixture.map(), 0, fixture.inputs(), energy, 15).isEmpty());
        }
    }

    private record Fixture(RecipeMapId map, List<FluidVolume> inputs,
                           FluidVolume output, long duration) {}

    private static FluidVolume fluid(String path, long amount) {
        return new FluidVolume(FluidId.gt6Modern(path), amount);
    }
}
