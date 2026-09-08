// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/** Immutable order-independent fluid recipe index with stable recipe-ID tie breaking. */
public final class FluidRecipeIndex {
    private final Map<InputKey, List<FluidProcessingRecipe>> candidates;
    private final Map<RecipeId, FluidProcessingRecipe> byId;

    public FluidRecipeIndex(Collection<FluidProcessingRecipe> recipes) {
        Objects.requireNonNull(recipes, "recipes");
        Map<InputKey, List<FluidProcessingRecipe>> mutable = new TreeMap<>();
        Map<RecipeId, FluidProcessingRecipe> mutableById = new TreeMap<>();
        Set<RecipeId> ids = new HashSet<>();
        for (FluidProcessingRecipe recipe : recipes) {
            Objects.requireNonNull(recipe, "recipes must not contain null");
            if (!ids.add(recipe.id())) {
                throw new IllegalArgumentException("Duplicate recipe ID: " + recipe.id());
            }
            mutableById.put(recipe.id(), recipe);
            mutable.computeIfAbsent(InputKey.of(recipe), ignored -> new ArrayList<>()).add(recipe);
        }
        Map<InputKey, List<FluidProcessingRecipe>> immutable = new LinkedHashMap<>();
        mutable.forEach((key, values) -> {
            values.sort(Comparator.comparing(FluidProcessingRecipe::id));
            immutable.put(key, List.copyOf(values));
        });
        candidates = Map.copyOf(immutable);
        byId = Map.copyOf(mutableById);
    }

    public Optional<FluidProcessingRecipe> find(
        RecipeMapId recipeMapId,
        int selector,
        Collection<FluidVolume> availableFluids,
        EnergyTypeId availableEnergyType,
        long availableUnitsPerTick
    ) {
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(availableFluids, "availableFluids");
        Objects.requireNonNull(availableEnergyType, "availableEnergyType");
        if (selector < 0 || availableUnitsPerTick < 0) {
            throw new IllegalArgumentException("Selector and available power must not be negative");
        }
        Map<FluidId, Long> amounts = normalize(availableFluids);
        return candidates.getOrDefault(new InputKey(recipeMapId, selector), List.of()).stream()
            .filter(recipe -> recipe.requiredEnergy().energyType().equals(availableEnergyType))
            .filter(recipe -> recipe.requiredEnergy().unitsPerTick() <= availableUnitsPerTick)
            .filter(recipe -> hasEveryInput(recipe, amounts))
            .findFirst();
    }

    public Optional<FluidProcessingRecipe> findById(RecipeId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    /** Recipe.findRecipe's explicit identity-only query; does not fabricate available fluid quantities. */
    public Optional<FluidProcessingRecipe> findIgnoringAmounts(RecipeMapId recipeMapId, int selector,
            Collection<FluidId> availableFluidIds, EnergyTypeId availableEnergyType, long availableUnitsPerTick) {
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(availableEnergyType, "availableEnergyType");
        if (selector < 0 || availableUnitsPerTick < 0) {
            throw new IllegalArgumentException("Selector and available power must not be negative");
        }
        var identities = Set.copyOf(Objects.requireNonNull(availableFluidIds, "availableFluidIds"));
        return candidates.getOrDefault(new InputKey(recipeMapId, selector), List.of()).stream()
            .filter(recipe -> recipe.requiredEnergy().energyType().equals(availableEnergyType))
            .filter(recipe -> recipe.requiredEnergy().unitsPerTick() <= availableUnitsPerTick)
            .filter(recipe -> recipe.fluidInputs().stream().allMatch(input -> identities.contains(input.fluidId())))
            .findFirst();
    }

    public int size() {
        return byId.size();
    }

    private static boolean hasEveryInput(
        FluidProcessingRecipe recipe,
        Map<FluidId, Long> available
    ) {
        return recipe.fluidInputs().stream().allMatch(required ->
            available.getOrDefault(required.fluidId(), 0L) >= required.amountMb()
        );
    }

    private static Map<FluidId, Long> normalize(Collection<FluidVolume> fluids) {
        Map<FluidId, Long> result = new TreeMap<>();
        for (FluidVolume volume : fluids) {
            Objects.requireNonNull(volume, "availableFluids must not contain null");
            result.merge(volume.fluidId(), volume.amountMb(), Math::addExact);
        }
        return result;
    }

    private record InputKey(RecipeMapId recipeMapId, int selector)
        implements Comparable<InputKey> {
        private static InputKey of(FluidProcessingRecipe recipe) {
            return new InputKey(recipe.recipeMapId(), recipe.selector());
        }

        @Override
        public int compareTo(InputKey other) {
            int mapOrder = recipeMapId.compareTo(other.recipeMapId);
            return mapOrder != 0 ? mapOrder : Integer.compare(selector, other.selector);
        }
    }
}
