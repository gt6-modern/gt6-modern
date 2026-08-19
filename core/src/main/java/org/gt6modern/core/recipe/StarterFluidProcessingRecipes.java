// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;

/** The first provenance-audited GT6 fluid-only recipe. */
public final class StarterFluidProcessingRecipes {
    public static final FluidProcessingRecipe MOLTEN_BRONZE = new FluidProcessingRecipe(
        RecipeId.gt6Modern("mixer/molten_bronze"),
        StarterRecipeMaps.MIXER,
        2,
        List.of(
            new FluidVolume(StarterFluids.MOLTEN_COPPER, 3),
            new FluidVolume(StarterFluids.MOLTEN_TIN, 1)
        ),
        List.of(new FluidVolume(StarterFluids.MOLTEN_BRONZE, 4)),
        4,
        new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16)
    );

    private StarterFluidProcessingRecipes() {
    }

    public static List<FluidProcessingRecipe> all() {
        return List.of(MOLTEN_BRONZE);
    }
}
