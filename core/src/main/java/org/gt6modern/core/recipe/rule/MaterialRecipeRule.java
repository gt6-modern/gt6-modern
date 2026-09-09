// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;

/** RecipeMapHandlerMaterial: preserve the prefix while replacing its material. */
public record MaterialRecipeRule(RecipeId idPrefix, RecipeMapId map,
        MaterialId inputMaterial, MaterialId outputMaterial, List<RecipeIngredient> additionalInputs,
        List<FluidVolume> fluidInputsPerUnit, List<FluidVolume> fluidOutputsPerUnit,
        long durationPerUnit, EnergyRequirement energy, Predicate<FormCatalogEntry> condition) {
    public Optional<UniversalProcessingRecipe> expand(FormCatalogEntry form,
            RecipeMaterialOutputs.FormResolver resolver) {
        return Optional.empty();
    }
}
