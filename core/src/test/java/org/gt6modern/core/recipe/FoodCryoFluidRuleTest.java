// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class FoodCryoFluidRuleTest {
    @Test
    void fruitJuiceAndSweetTeaUseSourceCryoEnergyNotElectricity() {
        // Food L829, native Cryo Mixer CU binding Loader_MultiTileEntities1628.
        var inputs = List.of(new FluidVolume(FluidId.gt6Modern("hellderberryjuice"), 125),
            new FluidVolume(FluidId.gt6Modern("sweettea"), 125));
        var index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        var match = index.find(StarterRecipeMaps.CRYO_MIXER, 0, inputs,
            EnergyTypeId.gt6Modern("cryo"), 16);
        assertTrue(match.isPresent(), "FRUIT_JUICE cryogenic tea rule missing");
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("icetea"), 250)),
            match.orElseThrow().fluidOutputs());
        assertEquals(16, match.orElseThrow().durationTicks());
        assertTrue(index.find(StarterRecipeMaps.CRYO_MIXER, 0, inputs,
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }
}
