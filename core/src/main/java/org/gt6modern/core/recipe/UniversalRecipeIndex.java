// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.FluidId;

public final class UniversalRecipeIndex {
    private final List<UniversalProcessingRecipe> recipes;

    /** Source RecipeMap lookup; the caller's machine owns packet-family admission. */
    public Optional<UniversalRecipeMatch> findMachineDriven(RecipeMapId map, int selector,
            List<RecipeItemStack> items, List<FluidVolume> fluids, long maximumRate) {
        if(selector<0 || maximumRate<0) throw new IllegalArgumentException("Negative selector or maximum machine rate");
        for(var recipe:recipes) {
            if(!recipe.energyProfile().isStandard()
                    || !recipe.recipeMapId().equals(map) || recipe.selector()!=selector
                    || recipe.energy().unitsPerTick()>maximumRate) continue;
            var match=UniversalRecipeMatcher.match(recipe,items,fluids);
            if(match.isPresent()) return match;
        }
        return Optional.empty();
    }

    public Optional<UniversalRecipeMatch> find(RecipeMapId map, int selector,
            List<RecipeItemStack> items, List<FluidVolume> fluids,
            EnergyTypeId energyType, long unitsPerTick) {
        if (selector < 0 || unitsPerTick < 0) throw new IllegalArgumentException("Negative selector or available power");
        for (var recipe : recipes) {
            if (!recipe.energyProfile().isStandard()
                    || !recipe.recipeMapId().equals(map) || recipe.selector() != selector
                    || recipe.energy().unitsPerTick() > unitsPerTick
                    || recipe.energy().unitsPerTick() > 0 && !recipe.energy().energyType().equals(energyType)) continue;
            var match = UniversalRecipeMatcher.match(recipe, items, fluids);
            if (match.isPresent()) return match;
        }
        return Optional.empty();
    }

    public Optional<UniversalRecipeMatch> findManual(RecipeMapId map,
            List<RecipeItemStack> items, List<FluidVolume> fluids, long maximumRate) {
        if (maximumRate < 0) throw new IllegalArgumentException("Negative maximum manual rate");
        for (var recipe : recipes) {
            if (!recipe.energyProfile().isStandard()
                    || !recipe.recipeMapId().equals(map) || recipe.selector() != 0
                    || recipe.energy().unitsPerTick() > maximumRate) continue;
            var match = UniversalRecipeMatcher.match(recipe, items, fluids);
            if (match.isPresent()) return match;
        }
        return Optional.empty();
    }

    /** Legacy RecipeMap.mMinInputTankSizes: largest individual requirement by map and fluid. */
    public long maxIndividualFluidInputAmount(RecipeMapId map, FluidId fluid) {
        java.util.Objects.requireNonNull(map, "map");
        java.util.Objects.requireNonNull(fluid, "fluid");
        long maximum = 0;
        for (var recipe : recipes) {
            if (!recipe.recipeMapId().equals(map)) continue;
            for (var input : recipe.fluidInputs()) {
                if (input.fluidId().equals(fluid)) maximum = Math.max(maximum, input.amountMb());
            }
        }
        return maximum;
    }

    public boolean containsInput(RecipeMapId map, RecipeItemStack item) {
        return recipes.stream().anyMatch(recipe -> recipe.energyProfile().isStandard()
            && recipe.recipeMapId().equals(map)
            && recipe.itemInputs().stream().anyMatch(ingredient ->
                ingredient.selector().matches(item, recipe.flags().noNBTChecks())));
    }

    public UniversalRecipeIndex(Collection<UniversalProcessingRecipe> recipes) {
        var byId = new java.util.TreeMap<RecipeId, UniversalProcessingRecipe>();
        for (var recipe : recipes) {
            if (byId.put(recipe.id(), recipe) != null) {
                throw new IllegalArgumentException("Duplicate recipe ID: " + recipe.id());
            }
        }
        // Source Recipe.RecipeMap.findRecipeInternal searches item-hash candidate maps before
        // the fluid map. Within each class RecipeId order is retained. A recipe is item-bearing
        // when at least one required ingredient has a non-EmptySlot selector (a zero-count
        // catalyst still requires a physical item; EmptySlot-only is not a physical item).
        var itemBearing = new java.util.ArrayList<UniversalProcessingRecipe>(byId.size());
        var itemless = new java.util.ArrayList<UniversalProcessingRecipe>();
        for (var recipe : byId.values()) {
            boolean actualItem = false;
            for (var ingredient : recipe.itemInputs()) {
                if (!(ingredient.selector() instanceof RecipeItemSelector.EmptySlot)) {
                    actualItem = true;
                    break;
                }
            }
            (actualItem ? itemBearing : itemless).add(recipe);
        }
        itemBearing.addAll(itemless);
        this.recipes = List.copyOf(itemBearing);
    }

    public Optional<UniversalRecipeMatch> find(RecipeMapId map,
            List<RecipeItemStack> items, List<FluidVolume> fluids,
            EnergyTypeId energyType, long unitsPerTick) {
        return find(map, 0, items, fluids, energyType, unitsPerTick);
    }
}
