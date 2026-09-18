// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeEnergyProfile;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Lossless runtime-neutral projection of the signed Fusion source descriptors. */
public final class OtherFusionProcessingRecipes {
    private OtherFusionProcessingRecipes() {
    }

    public static List<UniversalProcessingRecipe> all() {
        return OtherFusionRuleDefinitions.all().stream()
            .map(OtherFusionProcessingRecipes::adapt)
            .toList();
    }

    private static UniversalProcessingRecipe adapt(OtherFusionRuleDefinitions.Definition source) {
        Optional<RecipeEnergyProfile.Production> production = source.legacyEuPerTick() < 0
            ? Optional.of(new RecipeEnergyProfile.Production(
                StarterEnergyTypes.ELECTRICITY,
                Math.negateExact(source.legacyEuPerTick())
            ))
            : Optional.empty();
        RecipeEnergyProfile profile = new RecipeEnergyProfile(production, true);
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("other/fusion/source_" + source.sourceLine()
                + "/selector_" + source.selector()),
            StarterRecipeMaps.FUSION,
            List.of(),
            source.itemOutputs(),
            Collections.nCopies(source.itemOutputs().size(), 10_000),
            source.fluidInputs(),
            source.fluidOutputs(),
            source.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0),
            source.specialValue(),
            source.flags(),
            source.selector(),
            profile
        );
    }
}

