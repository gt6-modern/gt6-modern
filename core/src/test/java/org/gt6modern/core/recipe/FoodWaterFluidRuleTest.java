// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class FoodWaterFluidRuleTest {
    @Test
    void sourceFourWaterFamilyMakesSodaWithActualGasUnitConversion() {
        // Food601, FL689, CO2 1000mB/U: 250 water + U4 gas -> 250 soda.
        var index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        for (String water : List.of("minecraft:water", "gt6modern:potion_mineralwater",
                "gt6modern:distilled_water", "gt6modern:spectral_dew")) {
            var match = index.find(StarterRecipeMaps.INJECTOR, 0,
                List.of(new FluidVolume(FluidId.parse(water), 250),
                    new FluidVolume(FluidId.gt6Modern("carbon_dioxide"), 250)),
                StarterEnergyTypes.ELECTRICITY, 16);
            assertTrue(match.isPresent(), "Food601 soda water-family member missing: " + water);
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("soda"), 250)),
                match.orElseThrow().fluidOutputs());
            assertEquals(16, match.orElseThrow().durationTicks());
        }
    }
}
