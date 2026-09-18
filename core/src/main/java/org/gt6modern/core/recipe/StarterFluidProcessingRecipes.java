// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes;

/** The provenance-audited GT6 fluid-only recipe set (starter slice + reviewed chem batches). */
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
        return java.util.stream.Stream.of(
            java.util.stream.Stream.of(MOLTEN_BRONZE),
            GeneratedReviewedFluidProcessingRecipes.all().stream(),
            org.gt6modern.core.recipe.rule.FoodFluidRuleCatalog.all().stream()
        ).flatMap(java.util.function.Function.identity()).toList();
    }
}
