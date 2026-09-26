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
    public MaterialRecipeRule {
        java.util.Objects.requireNonNull(idPrefix);
        java.util.Objects.requireNonNull(map);
        java.util.Objects.requireNonNull(inputMaterial);
        java.util.Objects.requireNonNull(outputMaterial);
        java.util.Objects.requireNonNull(energy);
        java.util.Objects.requireNonNull(condition);
        additionalInputs = List.copyOf(additionalInputs);
        fluidInputsPerUnit = List.copyOf(fluidInputsPerUnit);
        fluidOutputsPerUnit = List.copyOf(fluidOutputsPerUnit);
        if (durationPerUnit < 0) throw new IllegalArgumentException("Negative material duration");
    }
    public Optional<UniversalProcessingRecipe> expand(FormCatalogEntry form,
            RecipeMaterialOutputs.FormResolver resolver) {
        if (!condition.test(form)) return Optional.empty();
        org.gt6modern.core.material.MaterialAmount amount;
        try {
            amount = RuleMaterialEvaluator.formAmount(form.materialAmountExpression(), form.path());
        } catch (RuleMaterialEvaluator.FixedMaterialAmountUnavailableException noPositiveSourceAmount) {
            // HandlerMaterial130 excludes non-material prefixes, including source ore_raw=-1.
            // Only this structural exclusion is swallowed; evaluation data bugs propagate.
            return Optional.empty();
        }
        var input = resolver.resolve(inputMaterial, form.path(), 1);
        var output = resolver.resolve(outputMaterial, form.path(), 1);
        if (input.isEmpty() || output.isEmpty()) return Optional.empty();
        var stack = input.orElseThrow();
        var ingredients = new java.util.ArrayList<RecipeIngredient>();
        ingredients.add(new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), 1));
        ingredients.addAll(additionalInputs);
        boolean checksLegacyNbt = ingredients.stream().anyMatch(ingredient -> switch (ingredient.selector()) {
            case RecipeItemSelector.Item item -> item.legacyNbt().isPresent();
            case RecipeItemSelector.Tag tag -> tag.legacyNbt().isPresent();
            default -> false;
        });
        var fluidInputs = scale(fluidInputsPerUnit, amount, true);
        var fluidOutputs = scale(fluidOutputsPerUnit, amount, false);
        long ticks = Math.max(1, RecipeRuleArithmetic.materialInputFluid(durationPerUnit, amount));
        return Optional.of(new UniversalProcessingRecipe(new RecipeId(idPrefix.value().namespace(),
            idPrefix.value().path() + "/" + form.path()), map, ingredients, List.of(output.orElseThrow()),
            List.of(10000), fluidInputs, fluidOutputs, ticks, energy, 0,
            new RecipeFlags(false, !checksLegacyNbt, true)));
    }
    private static List<FluidVolume> scale(List<FluidVolume> fluids,
            org.gt6modern.core.material.MaterialAmount amount, boolean input) {
        var result = new java.util.ArrayList<FluidVolume>();
        for (var fluid : fluids) {
            long scaled = input ? RecipeRuleArithmetic.materialInputFluid(fluid.amountMb(), amount)
                : RecipeRuleArithmetic.materialOutputFluid(fluid.amountMb(), amount);
            // Recipe constructor's FL.zero removes amounts below 1, without deleting solid output.
            if (scaled > 0) result.add(new FluidVolume(fluid.fluidId(), scaled));
        }
        return List.copyOf(result);
    }
}

