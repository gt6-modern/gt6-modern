// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.fluid.FluidVolume;

/** General recipe shape retaining actual items without a material-primary alias. */
public record UniversalProcessingRecipe(RecipeId id, RecipeMapId recipeMapId,
    List<RecipeIngredient> itemInputs, List<RecipeItemStack> itemOutputs,
    List<Integer> outputChances, List<FluidVolume> fluidInputs,
    List<FluidVolume> fluidOutputs, long durationTicks, EnergyRequirement energy,
    long specialValue, RecipeFlags flags, int selector, RecipeEnergyProfile energyProfile) {
    public UniversalProcessingRecipe(RecipeId id, RecipeMapId recipeMapId,
            List<RecipeIngredient> itemInputs, List<RecipeItemStack> itemOutputs,
            List<Integer> outputChances, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, long durationTicks, EnergyRequirement energy,
            long specialValue, RecipeFlags flags) {
        this(id, recipeMapId, itemInputs, itemOutputs, outputChances, fluidInputs, fluidOutputs,
            durationTicks, energy, specialValue, flags, 0, RecipeEnergyProfile.STANDARD);
    }
    public UniversalProcessingRecipe(RecipeId id, RecipeMapId recipeMapId,
            List<RecipeIngredient> itemInputs, List<RecipeItemStack> itemOutputs,
            List<Integer> outputChances, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, long durationTicks, EnergyRequirement energy,
            long specialValue, RecipeFlags flags, int selector) {
        this(id, recipeMapId, itemInputs, itemOutputs, outputChances, fluidInputs, fluidOutputs,
            durationTicks, energy, specialValue, flags, selector, RecipeEnergyProfile.STANDARD);
    }
    public UniversalProcessingRecipe {
        java.util.Objects.requireNonNull(id, "id");
        java.util.Objects.requireNonNull(recipeMapId, "recipeMapId");
        java.util.Objects.requireNonNull(energy, "energy");
        java.util.Objects.requireNonNull(flags, "flags");
        java.util.Objects.requireNonNull(energyProfile, "energyProfile");
        itemInputs = List.copyOf(itemInputs);
        itemOutputs = List.copyOf(itemOutputs);
        fluidInputs = List.copyOf(fluidInputs);
        fluidOutputs = List.copyOf(fluidOutputs);
        outputChances = outputChances == null
            ? java.util.Collections.nCopies(itemOutputs.size(), 10_000)
            : compactChances(normalizeChances(outputChances));
        if (itemInputs.isEmpty() && fluidInputs.isEmpty()) {
            throw new IllegalArgumentException("Recipe needs at least one input or template");
        }
        if (itemOutputs.isEmpty() && fluidOutputs.isEmpty()) {
            throw new IllegalArgumentException("Recipe needs at least one output");
        }
        if (itemOutputs.stream().anyMatch(output -> output.itemCount() <= 0)) {
            throw new IllegalArgumentException("Empty physical slot is not a recipe output");
        }
        if (durationTicks <= 0 || specialValue < 0 || selector < 0 || outputChances.size() != itemOutputs.size()
                || outputChances.stream().anyMatch(chance -> chance < 0 || chance > 10_000)) {
            throw new IllegalArgumentException("Invalid recipe duration, special value or chances");
        }
        if (energyProfile.specialValueIsStartupEnergy() && specialValue == 0) {
            throw new IllegalArgumentException("Startup-energy profile needs a positive special value");
        }
    }

    /**
     * Shares one backing instance for equal-value chance rows: catalog expansion repeats the
     * same all-guaranteed (and other uniform) chance lists across thousands of recipes.
     * Content equality, ordering and immutability are unchanged.
     */
    private static List<Integer> compactChances(List<Integer> chances) {
        int size = chances.size();
        if (size == 0) return List.of();
        if (size == 1) return uniformChances(1, chances.get(0));
        int first = chances.get(0);
        for (int index = 1; index < size; index++) {
            if (chances.get(index).intValue() != first) return List.copyOf(chances);
        }
        return uniformChances(size, first);
    }

    /**
     * Legacy contract ({@link ProcessingRecipe#outputChanceBasisPoints}): a stored
     * {@link ProcessingRecipe#UNSET_CHANCE} is an unset chance and means a guaranteed
     * output. This model normalizes it at construction so the planner's roll path
     * can never observe it — a raw 0 there would mean the opposite semantic
     * (never produce), and a legacy recipe converted via
     * {@code UniversalProcessingRecipeManager} would silently lose its outputs.
     */
    private static List<Integer> normalizeChances(List<Integer> chances) {
        if (chances.stream().noneMatch(chance -> chance == ProcessingRecipe.UNSET_CHANCE)) {
            return chances;
        }
        return chances.stream()
            .map(chance -> chance == ProcessingRecipe.UNSET_CHANCE
                ? ProcessingRecipe.FULL_CHANCE : chance)
            .toList();
    }

    /** Shared backing instances for the uniform chance lists catalog expansion repeats. */
    private static final List<List<Integer>> SHARED_UNIFORM = List.of(
        List.of(),
        List.of(10000),
        List.of(10000, 10000),
        List.of(10000, 10000, 10000),
        List.of(10000, 10000, 10000, 10000),
        List.of(10000, 10000, 10000, 10000, 10000),
        List.of(10000, 10000, 10000, 10000, 10000, 10000));

    private static List<Integer> uniformChances(int size, int value) {
        if (value == 10_000 && size < SHARED_UNIFORM.size()) return SHARED_UNIFORM.get(size);
        return java.util.Collections.nCopies(size, value);
    }
}
