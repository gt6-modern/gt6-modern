// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeMatcherTest {
    private static final NamespacedId FRUIT = NamespacedId.parse("c:fruits");
    private static final NamespacedId RED = NamespacedId.parse("c:red_foods");
    private static final NamespacedId NAME = NamespacedId.parse("minecraft:custom_name");

    @Test
    void overlappingTagsBacktrackToFeasibleDistinctSlotAllocation() {
        var recipe = recipe(List.of(
            new RecipeIngredient(new RecipeItemSelector.Tag(FRUIT, Map.of()), 1),
            new RecipeIngredient(new RecipeItemSelector.Tag(RED, Map.of()), 1)), List.of());
        var apple = stack("minecraft:apple", Set.of(FRUIT, RED), Map.of());
        var berry = stack("minecraft:sweet_berries", Set.of(FRUIT), Map.of());
        var match = UniversalRecipeMatcher.match(recipe, List.of(apple, berry), List.of()).orElseThrow();
        assertEquals(List.of(new RecipeItemAllocation(0, 1, 1),
            new RecipeItemAllocation(1, 0, 1)), match.itemAllocations());
    }

    @Test
    void templateReservesItsOwnSlotAndReturnsNoConsumption() {
        var selector = new RecipeItemSelector.Item(NamespacedId.parse("minecraft:apple"), Map.of());
        var recipe = recipe(List.of(new RecipeIngredient(selector, 1),
            new RecipeIngredient(selector, 0)), List.of());
        var apple = stack("minecraft:apple", Set.of(), Map.of());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(apple), List.of()).isEmpty(),
            "Recipe.checkStacksEqual marks a catalyst slot checked as well");
        var match = UniversalRecipeMatcher.match(recipe, List.of(apple, apple), List.of()).orElseThrow();
        assertEquals(List.of(new RecipeItemAllocation(0, 0, 1),
            new RecipeItemAllocation(1, 1, 0)), match.itemAllocations());
    }

    @Test
    void effectiveComponentPredicateSelectsOnlyExactCanonicalValue() {
        var recipe = recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse("minecraft:apple"), Map.of(NAME, "\"Preserved\"")), 1)), List.of());
        var normal = stack("minecraft:apple", Set.of(), Map.of());
        var named = stack("minecraft:apple", Set.of(), Map.of(NAME, "\"Preserved\""));
        var match = UniversalRecipeMatcher.match(recipe, List.of(normal, named), List.of()).orElseThrow();
        assertEquals(1, match.itemAllocations().getFirst().slotIndex());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(normal), List.of()).isEmpty());
    }

    @Test
    void fluidOnlyAndPowerOnlyTemplateRecipesReachMapIndex() {
        var fluid = new FluidVolume(StarterFluids.STEAM, 750);
        var fluidRecipe = recipe(List.of(), List.of(fluid));
        var index = new UniversalRecipeIndex(List.of(fluidRecipe));
        var match = index.find(StarterRecipeMaps.CRUSHER, List.of(), List.of(fluid),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow();
        assertEquals(List.of(fluid), match.consumedFluids());
        var templateRecipe = recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse("minecraft:apple"), Map.of()), 0)), List.of());
        assertEquals(0, new UniversalRecipeIndex(List.of(templateRecipe)).find(
            StarterRecipeMaps.CRUSHER, List.of(stack("minecraft:apple", Set.of(), Map.of())),
            List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow()
            .itemAllocations().getFirst().consumedCount());
    }

    @Test
    void selectorMatchesPresenceOfTagAndCanonicalComponentSubset() {
        var selector = new RecipeItemSelector.Tag(FRUIT, Map.of(NAME, "\"Kept\""));
        assertTrue(selector.matches(stack("minecraft:apple", Set.of(FRUIT),
            Map.of(NAME, "\"Kept\""))));
    }

    private static UniversalProcessingRecipe recipe(List<RecipeIngredient> inputs, List<FluidVolume> fluids) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/universal"),
            StarterRecipeMaps.CRUSHER, inputs,
            List.of(stack("minecraft:flint", Set.of(), Map.of())), List.of(10_000), fluids,
            List.of(), 48, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static RecipeItemStack stack(String id, Set<NamespacedId> tags,
            Map<NamespacedId, String> components) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, tags, components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
