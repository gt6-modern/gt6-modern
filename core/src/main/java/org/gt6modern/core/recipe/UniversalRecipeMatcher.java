// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Objects;
import java.util.TreeMap;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

public final class UniversalRecipeMatcher {
    private UniversalRecipeMatcher() {}

    public static Optional<UniversalRecipeMatch> match(UniversalProcessingRecipe recipe,
            List<RecipeItemStack> items, List<FluidVolume> fluids) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(fluids, "fluids");
        var availableFluids = new TreeMap<FluidId, Long>();
        for (FluidVolume volume : fluids) {
            availableFluids.merge(volume.fluidId(), volume.amountMb(), Math::addExact);
        }
        for (FluidVolume required : recipe.fluidInputs()) {
            long available = availableFluids.getOrDefault(required.fluidId(), 0L);
            if (available < required.amountMb()) return Optional.empty();
            availableFluids.put(required.fluidId(), available - required.amountMb());
        }
        int ingredients = recipe.itemInputs().size();
        if (ingredients > items.size()) return Optional.empty();
        boolean[][] compatible = new boolean[ingredients][items.size()];
        for (int ingredient = 0; ingredient < ingredients; ingredient++) {
            var required = recipe.itemInputs().get(ingredient);
            for (int slot = 0; slot < items.size(); slot++) {
                var item = items.get(slot);
                long minimum = required.selector() instanceof RecipeItemSelector.EmptySlot ? 0 : Math.max(1, required.itemCount());
                compatible[ingredient][slot] = item.itemCount() >= minimum
                    && required.selector().matches(item, recipe.flags().noNBTChecks());
            }
        }
        int[] slotOwner = new int[items.size()];
        java.util.Arrays.fill(slotOwner, -1);
        // Reverse ingredient order preserves first-ingredient preference for lower slots
        // while still moving later ingredients along augmenting paths when needed.
        for (int ingredient = ingredients - 1; ingredient >= 0; ingredient--) {
            if (!augment(ingredient, compatible, slotOwner, new boolean[items.size()])) {
                return Optional.empty();
            }
        }
        int[] assignedSlot = new int[ingredients];
        for (int slot = 0; slot < slotOwner.length; slot++) {
            if (slotOwner[slot] >= 0) assignedSlot[slotOwner[slot]] = slot;
        }
        List<RecipeItemAllocation> allocations = new ArrayList<>();
        for (int ingredient = 0; ingredient < ingredients; ingredient++) {
            allocations.add(new RecipeItemAllocation(ingredient, assignedSlot[ingredient],
                recipe.itemInputs().get(ingredient).itemCount()));
        }
        return Optional.of(new UniversalRecipeMatch(recipe, allocations, recipe.fluidInputs()));
    }

    // O(ingredients * edges), including Hall-deficient inventories. Each physical slot
    // is visited at most once per augment attempt; no permutation enumeration occurs.
    private static boolean augment(int ingredient, boolean[][] compatible,
            int[] slotOwner, boolean[] visited) {
        for (int slot = 0; slot < slotOwner.length; slot++) {
            if (!compatible[ingredient][slot] || visited[slot]) continue;
            visited[slot] = true;
            if (slotOwner[slot] < 0 || augment(slotOwner[slot], compatible, slotOwner, visited)) {
                slotOwner[slot] = ingredient;
                return true;
            }
        }
        return false;
    }
}
