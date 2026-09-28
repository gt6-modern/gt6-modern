// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.*;

/** Executable source prefix-handler template; domain owners retain source and predicate provenance. */
public record PrefixRecipeRule(RecipeId idPrefix, RecipeMapId map,
        List<FormAmount> inputs, List<FormAmount> outputs,
        List<RecipeIngredient> additionalInputs, List<RecipeItemStack> additionalOutputs,
        List<Integer> chances, List<FluidVolume> fluidInputsPerUnit, List<FluidVolume> fluidOutputsPerUnit,
        long durationTicks, long multiplier, EnergyRequirement energy, boolean flatFluidCosts,
        boolean pulverizedRemains, Transform transform, Predicate<RuleMaterialProfile> condition) {
    @FunctionalInterface
    public interface InputSelectorResolver {
        Optional<RecipeItemSelector> resolve(MaterialId material, String formPath, long count);
    }

    public record FormAmount(String formPath, long sourceUnits, long count) {
        public FormAmount(String formPath, MaterialAmount amountPerItem, long count) {
            this(formPath, amountPerItem.units(), count);
        }
        public FormAmount {
            if (formPath == null || formPath.isBlank() || count < 0) throw new IllegalArgumentException("Invalid prefix amount");
        }
        /** Only ordinary positive-material prefixes have a MaterialAmount; ore_raw uses sourceUnits=-1. */
        public MaterialAmount amountPerItem() { return new MaterialAmount(sourceUnits); }
    }
    public enum Transform { IDENTITY, FORGING, PULVERIZING }

    /** The only two flag shapes this template family emits; shared instead of one record per expanded recipe. */
    private static final RecipeFlags FLAGS_CHECKS_LEGACY_NBT = new RecipeFlags(false, false, true);
    private static final RecipeFlags FLAGS_NO_LEGACY_NBT_CHECK = new RecipeFlags(false, true, true);

    public PrefixRecipeRule {
        java.util.Objects.requireNonNull(idPrefix);
        java.util.Objects.requireNonNull(map);
        java.util.Objects.requireNonNull(energy);
        java.util.Objects.requireNonNull(transform);
        java.util.Objects.requireNonNull(condition);
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
        additionalInputs = List.copyOf(additionalInputs);
        additionalOutputs = List.copyOf(additionalOutputs);
        fluidInputsPerUnit = List.copyOf(fluidInputsPerUnit);
        fluidOutputsPerUnit = List.copyOf(fluidOutputsPerUnit);
        chances = chances == null ? List.of() : List.copyOf(chances);
        if (multiplier < 0) throw new IllegalArgumentException("Negative prefix multiplier");
    }

    public Optional<UniversalProcessingRecipe> expand(RuleMaterialProfile material,
            RecipeMaterialOutputs.FormResolver resolver, Function<MaterialId, RuleMaterialProfile> profiles) {
        return expand(material, (inputMaterial, formPath, count) ->
            resolver.resolve(inputMaterial, formPath, count).map(stack ->
                new RecipeItemSelector.Item(stack.itemId(), stack.components())), resolver, profiles);
    }

    public Optional<UniversalProcessingRecipe> expand(RuleMaterialProfile material,
            InputSelectorResolver inputResolver, RecipeMaterialOutputs.FormResolver resolver,
            Function<MaterialId, RuleMaterialProfile> profiles) {
        if (material.hasProperty("INVALID_MATERIAL") || !condition.test(material)) return Optional.empty();
        var target = switch (transform) {
            case IDENTITY -> material;
            case FORGING -> profiles.apply(material.forging().materialId());
            case PULVERIZING -> profiles.apply(material.pulverizing().materialId());
        };
        var recipeInputs = new java.util.ArrayList<RecipeIngredient>(inputs.size() + additionalInputs.size());
        for (var input : inputs) {
            var selector = inputResolver.resolve(
                material.materialId(), input.formPath(), Math.max(1, input.count())
            );
            if (selector.isEmpty()) return Optional.empty();
            recipeInputs.add(new RecipeIngredient(selector.orElseThrow(), input.count()));
        }
        recipeInputs.addAll(additionalInputs);
        var outputCapacity = outputs.size() + additionalOutputs.size() + 1;
        var recipeOutputs = new java.util.ArrayList<RecipeItemStack>(outputCapacity);
        var outputChances = new java.util.ArrayList<Integer>(outputCapacity);
        int sourceOutput = 0;
        for (var output : outputs) {
            var actual = resolver.resolve(target.materialId(), output.formPath(), output.count());
            if (actual.isEmpty()) return Optional.empty();
            recipeOutputs.add(actual.orElseThrow());
            outputChances.add(chance(sourceOutput++));
        }
        long inputUnits = units(inputs), outputUnits = units(outputs);
        long remainder = Math.subtractExact(inputUnits, outputUnits);
        if (pulverizedRemains && remainder >= MaterialAmount.UNITS_PER_WHOLE / 72) {
            long pulverized = RecipeRuleArithmetic.materialOutputFluid(material.pulverizing().amount().units(),
                new MaterialAmount(remainder));
            var residual = RecipeMaterialOutputs.dust(material.pulverizing().materialId(), new MaterialAmount(pulverized), resolver);
            if (residual.isPresent()) {
                recipeOutputs.add(residual.orElseThrow());
                outputChances.add(chance(sourceOutput));
            }
            sourceOutput++;
        }
        for (var output : additionalOutputs) {
            recipeOutputs.add(output);
            outputChances.add(chance(sourceOutput++));
        }
        long ticks = durationTicks;
        if (ticks <= 0) {
            ticks = transform == Transform.FORGING
                ? RecipeRuleArithmetic.forgingDuration(new MaterialAmount(inputUnits < 0 ? Math.negateExact(inputUnits) : inputUnits),
                    energy.unitsPerTick(), material, target)
                : RecipeRuleArithmetic.prefixDuration(new MaterialAmount(Math.max(0, inputUnits)),
                    new MaterialAmount(Math.max(0, outputUnits)), multiplier, material);
            ticks = Math.max(1, ticks);
        }
        long fluidFactor = flatFluidCosts ? 1 : Math.addExact(1L, material.toolQuality());
        boolean checksLegacyNbt = recipeInputs.stream().anyMatch(input -> switch (input.selector()) {
            case RecipeItemSelector.Item item -> item.legacyNbt().isPresent();
            case RecipeItemSelector.Tag tag -> tag.legacyNbt().isPresent();
            default -> false;
        });
        return Optional.of(new UniversalProcessingRecipe(new RecipeId(idPrefix.value().namespace(),
            idPrefix.value().path() + "/" + material.materialId().value().path()), map, recipeInputs, recipeOutputs,
            outputChances, scale(fluidInputsPerUnit, fluidFactor), scale(fluidOutputsPerUnit, fluidFactor), ticks,
            energy, 0, checksLegacyNbt ? FLAGS_CHECKS_LEGACY_NBT : FLAGS_NO_LEGACY_NBT_CHECK));
    }
    private int chance(int index) {
        if (index >= chances.size() || chances.get(index) <= 0) return 10000;
        return chances.get(index);
    }
    private static long units(List<FormAmount> forms) {
        long result = 0;
        for (var form : forms) result = Math.addExact(result, Math.multiplyExact(form.sourceUnits(), form.count()));
        return result;
    }
    private static List<FluidVolume> scale(List<FluidVolume> volumes, long factor) {
        return volumes.stream().map(volume -> new FluidVolume(volume.fluidId(),
            Math.multiplyExact(volume.amountMb(), factor))).toList();
    }
}
