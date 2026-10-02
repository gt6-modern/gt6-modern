// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidVolume;

/**
 * Index over {@link UniversalProcessingRecipe} rows: the universal model's counterpart to
 * {@link RecipeIndex}, holding the catalog-driven 1,073-row surface rather than the 40
 * behaviour-locked legacy recipes.
 *
 * <p>The two indexes are deliberately not merged, for the same reason the two recipe records are
 * not (see {@link UniversalProcessingRecipe}): issue #277 leaves merge (A) versus freeze (B) to the
 * owner. This class documents the boundary instead of dissolving it.
 *
 * <p>Lookup walks the id-ordered list and rejects cheaply before matching: energy profile, recipe
 * map, selector and the caller's energy budget are all checked first, so only rows that can be
 * admitted reach {@link UniversalRecipeMatcher}. The constructor re-sorts through a {@code TreeMap}
 * rather than trusting the caller's order, which both fixes the first-match order to ascending
 * {@link RecipeId} and rejects duplicate ids. The scan's candidate labour is measured by
 * {@code UniversalRecipeIndexLabourTest}.
 */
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
        this.recipes = List.copyOf(byId.values());
    }

    public Optional<UniversalRecipeMatch> find(RecipeMapId map,
            List<RecipeItemStack> items, List<FluidVolume> fluids,
            EnergyTypeId energyType, long unitsPerTick) {
        return find(map, 0, items, fluids, energyType, unitsPerTick);
    }
}
