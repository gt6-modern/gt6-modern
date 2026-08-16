// SPDX-License-Identifier: LGPL-3.0-or-later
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
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.material.MaterialId;

/** Immutable, deterministic processing-recipe index keyed by map, material and form. */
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
     * Finds the lowest stable recipe ID in the matching input bucket that has enough items and KU/t.
     */
    public Optional<ProcessingRecipe> find(
        RecipeMapId recipeMapId,
        MaterialFormStack availableInput,
        long availableKineticPowerPerTick
    ) {
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(availableInput, "availableInput");
        if (availableKineticPowerPerTick < 0) {
            throw new IllegalArgumentException("Available kinetic power must not be negative");
        }

        List<ProcessingRecipe> candidates = recipesByInput.getOrDefault(
            InputKey.of(recipeMapId, availableInput),
            List.of()
        );
        return candidates.stream()
            .filter(recipe -> availableInput.itemCount() >= recipe.input().itemCount())
            .filter(recipe -> availableKineticPowerPerTick >= recipe.requiredPower().unitsPerTick())
            .findFirst();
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
