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
            ? java.util.Collections.nCopies(itemOutputs.size(),
                ProcessingRecipe.MAX_CHANCE_BASIS_POINTS)
            : compactChances(outputChances);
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
                || outputChances.stream().anyMatch(chance -> chance < 0
                    || chance > ProcessingRecipe.MAX_CHANCE_BASIS_POINTS)) {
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
     * Shared backing instances for the uniform chance lists catalog expansion repeats.
     *
     * <p>Model coexistence: this native universal model stores chances verbatim — a
     * literal {@code 0} is a real never-produce chance ({@code roll < 0} never hits).
     * That differs from the legacy {@link ProcessingRecipe} contract, where a stored
     * {@link ProcessingRecipe#UNSET_CHANCE} (0) is legacy-unset and means a guaranteed
     * output (see {@link ProcessingRecipe#outputChanceBasisPoints}). The two semantics
     * are reconciled only at the legacy -> universal adaptation boundary in
     * {@code UniversalProcessingRecipeManager.build}, which resolves legacy chances to
     * explicit basis points before constructing this model.</p>
     */
    private static final List<List<Integer>> SHARED_UNIFORM = List.of(
        List.of(),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
        List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS));

    private static List<Integer> uniformChances(int size, int value) {
        if (value == ProcessingRecipe.MAX_CHANCE_BASIS_POINTS && size < SHARED_UNIFORM.size()) {
            return SHARED_UNIFORM.get(size);
        }
        return java.util.Collections.nCopies(size, value);
    }
}
