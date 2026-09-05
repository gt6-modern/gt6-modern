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
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.material.MaterialId;

/**
 * Immutable, deterministic processing-recipe index keyed by map, material and form.
 *
 * <p>Matching supports the generalized model: multi item inputs (including 0-count template
 * inputs that must be present but are not consumed) and fluid inputs. Candidates are always
 * returned in ascending stable recipe-ID order regardless of registration order.</p>
 */
public final class RecipeIndex {
    private static final Comparator<ProcessingRecipe> RECIPE_ORDER =
        Comparator.comparing(ProcessingRecipe::id);

    private final Map<InputKey, List<ProcessingRecipe>> recipesByInput;
    private final Map<RecipeId, ProcessingRecipe> recipesById;
    private final int size;

    public RecipeIndex(Collection<ProcessingRecipe> recipes) {
        Objects.requireNonNull(recipes, "recipes");
        Map<InputKey, List<ProcessingRecipe>> mutableIndex = new TreeMap<>();
        Map<RecipeId, ProcessingRecipe> mutableById = new TreeMap<>();
        Set<RecipeId> ids = new HashSet<>();
        int recipeCount = 0;
        for (ProcessingRecipe recipe : recipes) {
            Objects.requireNonNull(recipe, "recipes must not contain null");
            if (!ids.add(recipe.id())) {
                throw new IllegalArgumentException("Duplicate recipe ID: " + recipe.id());
            }
            mutableById.put(recipe.id(), recipe);
            mutableIndex.computeIfAbsent(InputKey.of(recipe), ignored -> new ArrayList<>())
                .add(recipe);
            recipeCount++;
        }

        Map<InputKey, List<ProcessingRecipe>> immutableIndex = new LinkedHashMap<>();
        mutableIndex.forEach((key, candidates) -> {
            candidates.sort(RECIPE_ORDER);
            immutableIndex.put(key, List.copyOf(candidates));
        });
        recipesByInput = Map.copyOf(immutableIndex);
        recipesById = Map.copyOf(mutableById);
        size = recipeCount;
    }

    /**
     * Finds the lowest stable recipe ID matching the single available input and kinetic power.
     * Recipes that need additional consumed item inputs or any fluid input cannot match.
     */
    public Optional<ProcessingRecipe> find(
        RecipeMapId recipeMapId,
        MaterialFormStack availableInput,
        long availableKineticPowerPerTick
    ) {
        Objects.requireNonNull(availableInput, "availableInput");
        return find(recipeMapId, List.of(availableInput), List.of(), availableKineticPowerPerTick);
    }

    /**
     * Deterministic generalized lookup: the first recipe (by stable ID) whose consumed item
     * inputs, template item inputs, fluid inputs and per-tick power are all satisfied.
     */
    public Optional<ProcessingRecipe> find(
        RecipeMapId recipeMapId,
        List<MaterialFormStack> availableInputs,
        List<FluidVolume> availableFluids,
        long availableUnitsPerTick
    ) {
        return findInternal(
            recipeMapId, availableInputs, availableFluids, null, availableUnitsPerTick
        );
    }

    /** Generalized lookup that also rejects nonzero recipes from another energy family. */
    public Optional<ProcessingRecipe> find(
        RecipeMapId recipeMapId,
        List<MaterialFormStack> availableInputs,
        List<FluidVolume> availableFluids,
        EnergyTypeId availableEnergyType,
        long availableUnitsPerTick
    ) {
        Objects.requireNonNull(availableEnergyType, "availableEnergyType");
        return findInternal(
            recipeMapId, availableInputs, availableFluids,
            availableEnergyType, availableUnitsPerTick
        );
    }

    private Optional<ProcessingRecipe> findInternal(
        RecipeMapId recipeMapId,
        List<MaterialFormStack> availableInputs,
        List<FluidVolume> availableFluids,
        EnergyTypeId availableEnergyType,
        long availableUnitsPerTick
    ) {
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(availableInputs, "availableInputs");
        Objects.requireNonNull(availableFluids, "availableFluids");
        if (availableUnitsPerTick < 0) {
            throw new IllegalArgumentException("Available power must not be negative");
        }
        for (MaterialFormStack availableInput : availableInputs) {
            Objects.requireNonNull(availableInput, "availableInputs element");
        }
        for (FluidVolume availableFluid : availableFluids) {
            Objects.requireNonNull(availableFluid, "availableFluids element");
        }

        // Gather candidates from every bucket an available variant could key on. Each bucket is
        // pre-sorted by stable recipe ID at construction time, so a k-way merge walks the
        // deduplicated candidates in ascending ID order without a per-call TreeSet.
        List<List<ProcessingRecipe>> buckets = new ArrayList<>(availableInputs.size());
        for (MaterialFormStack availableInput : availableInputs) {
            buckets.add(recipesByInput.getOrDefault(
                InputKey.of(recipeMapId, availableInput),
                List.of()
            ));
        }
        int[] cursors = new int[buckets.size()];
        while (true) {
            ProcessingRecipe next = null;
            for (int i = 0; i < buckets.size(); i++) {
                List<ProcessingRecipe> bucket = buckets.get(i);
                int cursor = cursors[i];
                if (cursor < bucket.size()) {
                    ProcessingRecipe candidate = bucket.get(cursor);
                    if (next == null || candidate.id().compareTo(next.id()) < 0) {
                        next = candidate;
                    }
                }
            }
            if (next == null) {
                return Optional.empty();
            }
            // Advance every cursor whose head carries the emitted ID: a recipe reachable from
            // several inputs is considered exactly once, matching the previous Set semantics.
            for (int i = 0; i < buckets.size(); i++) {
                List<ProcessingRecipe> bucket = buckets.get(i);
                if (cursors[i] < bucket.size()
                    && bucket.get(cursors[i]).id().equals(next.id())) {
                    cursors[i]++;
                }
            }
            if (matchesItems(next, availableInputs)
                && matchesFluids(next, availableFluids)
                && (availableEnergyType == null
                    || next.energy().unitsPerTick() == 0
                    || next.energy().energyType().equals(availableEnergyType))
                && availableUnitsPerTick >= next.requiredPower().unitsPerTick()) {
                return Optional.of(next);
            }
        }
    }

    /** Consumed inputs need sufficient counts; template inputs only need presence. */
    private static boolean matchesItems(ProcessingRecipe recipe, List<MaterialFormStack> available) {
        for (RecipeItemInput required : recipe.itemInputs()) {
            long availableCount = countOf(available, required.variant());
            if (required.isConsumed()) {
                if (availableCount < required.itemCount()) {
                    return false;
                }
            } else if (availableCount < 1) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesFluids(ProcessingRecipe recipe, List<FluidVolume> available) {
        for (FluidVolume required : recipe.fluidInputs()) {
            long availableAmount = available.stream()
                .filter(volume -> volume.fluidId().equals(required.fluidId()))
                .mapToLong(FluidVolume::amountMb)
                .sum();
            if (availableAmount < required.amountMb()) {
                return false;
            }
        }
        return true;
    }

    private static long countOf(List<MaterialFormStack> available, MaterialFormVariant variant) {
        return available.stream()
            .filter(stack -> stack.variant().equals(variant))
            .mapToLong(MaterialFormStack::itemCount)
            .sum();
    }

    public int size() {
        return size;
    }

    public Optional<ProcessingRecipe> findById(RecipeId recipeId) {
        Objects.requireNonNull(recipeId, "recipeId");
        return Optional.ofNullable(recipesById.get(recipeId));
    }

    int candidateCount(RecipeMapId recipeMapId, MaterialFormStack input) {
        return recipesByInput.getOrDefault(InputKey.of(recipeMapId, input), List.of()).size();
    }

    private record InputKey(
        RecipeMapId recipeMapId,
        MaterialId materialId,
        MaterialFormId formId
    ) implements Comparable<InputKey> {
        private static InputKey of(ProcessingRecipe recipe) {
            return of(recipe.recipeMapId(), recipe.input());
        }

        private static InputKey of(RecipeMapId recipeMapId, MaterialFormStack input) {
            return new InputKey(
                recipeMapId,
                input.variant().materialId(),
                input.variant().formId()
            );
        }

        @Override
        public int compareTo(InputKey other) {
            int mapOrder = recipeMapId.compareTo(other.recipeMapId);
            if (mapOrder != 0) {
                return mapOrder;
            }
            int materialOrder = materialId.compareTo(other.materialId);
            return materialOrder != 0 ? materialOrder : formId.compareTo(other.formId);
        }
    }
}
