// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class UniversalRecipeSelectorTest {
    @Test
    void legacyFluidSelectorRemainsARequiredConditionInUnifiedIndex() {
        var water = new FluidVolume(FluidId.parse("minecraft:water"), 100);
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/selector"),
            StarterRecipeMaps.MIXER, List.of(), List.of(), List.of(), List.of(water), List.of(water),
            16, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, RecipeFlags.LEGACY_DEFAULTS, 2);
        var index = new UniversalRecipeIndex(List.of(recipe));
        assertTrue(index.find(StarterRecipeMaps.MIXER, 2, List.of(), List.of(water), StarterEnergyTypes.ELECTRICITY, 16).isPresent());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(), List.of(water), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.MIXER, 1, List.of(), List.of(water), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }
}
