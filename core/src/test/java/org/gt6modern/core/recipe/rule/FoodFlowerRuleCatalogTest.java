// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodFlowerRuleCatalog} (zero test references): the Crops flower
 * machine routes beyond the paired-flower rule, driven through the real registration listeners. */
class FoodFlowerRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_flower_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodFlowerRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void cinderpearlFeedsFourMachineRoutes() {
        var recipes = run("flowerCinderpearl");
        assertEquals(4, recipes.size(), "squeezer, juicer, shredder and mortar");
        long squeezers = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SQUEEZER)).count();
        long juicers = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.JUICER)).count();
        long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
        long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
        assertEquals(1, squeezers);
        assertEquals(1, juicers);
        assertEquals(1, shredders);
        assertEquals(1, mortars);
    }

    /** map|legacy line|energy type|units per tick|duration, one row per cinderpearl machine route. */
    private static final List<String> CINDERPEARL = List.of(
        "squeezer|62|kinetic_push|16|16",
        "juicer|63|kinetic_push|16|16",
        "shredder|64|kinetic_rotation|16|16",
        "mortar|65|kinetic_push|16|16");

    @Test
    void eachCinderpearlRouteCarriesItsExactMachineContract() {
        var recipes = run("flowerCinderpearl");
        assertEquals(CINDERPEARL.size(), recipes.size());
        for (String row : CINDERPEARL) {
            String[] cells = row.split("\\|", -1);
            String map = cells[0];
            // Select by the recipe map itself: matching on the id text would let a route carry the
            // wrong map and still be found by its name prefix.
            var recipe = recipes.values().stream()
                .filter(candidate -> candidate.recipeMapId().value().path().equals(map))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing " + map + " route"));
            String where = "cinderpearl " + map;
            assertTrue(recipe.id().value().path().contains("f05_crops_l" + cells[1]),
                "legacy line at " + where);
            assertEquals(cells[2], recipe.energy().energyType().value().path(), "energy type at " + where);
            assertEquals(Long.parseLong(cells[3]), recipe.energy().unitsPerTick(), "units at " + where);
            assertEquals(Long.parseLong(cells[4]), recipe.durationTicks(), "duration at " + where);

            assertEquals(1, recipe.itemInputs().size(), where);
            assertTrue(recipe.itemInputs().get(0).selector() instanceof RecipeItemSelector.Item,
                "item selector at " + where);
            var selector = (RecipeItemSelector.Item) recipe.itemInputs().get(0).selector();
            // The complete selector record: identity, components and legacy NBT all matter.
            assertEquals(new RecipeItemSelector.Item(
                NamespacedId.parse("gt6modern:custom_flower_item"), Map.of()), selector,
                "complete input selector at " + where);
            assertEquals(1L, recipe.itemInputs().get(0).itemCount(), "input count at " + where);

            // Execute the matching: the registered cinderpearl stack matches, anything else does not.
            var matching = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_flower_item"), 1,
                Set.of(FoodCropRuleCatalog.tag("flowerCinderpearl")), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
            assertTrue(selector.matches(matching), "the route must accept its own registration at " + where);
            var wrongItem = new RecipeItemStack(NamespacedId.parse("gt6modern:other_flower_item"), 1,
                Set.of(FoodCropRuleCatalog.tag("flowerCinderpearl")), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
            assertTrue(!selector.matches(wrongItem), "a different item must be rejected at " + where);
            var wrongComponents = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_flower_item"),
                1, Set.of(FoodCropRuleCatalog.tag("flowerCinderpearl")),
                Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:iron\""),
                RecipeComponentPatch.EMPTY, Optional.empty());
            // An empty component map means "any components": the selector accepts a stack that
            // carries components. Asserted so the semantics are pinned rather than assumed.
            assertTrue(selector.matches(wrongComponents),
                "a component-free selector must accept a stack carrying components at " + where);

            assertEquals(1, recipe.itemOutputs().size(), where);
            assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
                recipe.itemOutputs().get(0).itemId(), "output at " + where);
            assertEquals(1L, recipe.itemOutputs().get(0).itemCount(), "output count at " + where);
            assertEquals(List.of(10000), recipe.outputChances(), where);
        }
    }

    @Test
    void cerublossomProducesItsOwnTwoFluidRoutesOnly() {
        var recipes = run("flowerCerublossom");
        assertEquals(2, recipes.size(), "squeezer plus juicer");
        var maps = recipes.values().stream()
            .map(recipe -> recipe.recipeMapId().value().path())
            .collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("squeezer", "juicer"), maps,
            "cerublossom must not produce shredder or mortar routes");
        for (var recipe : recipes.values()) {
            String map = recipe.recipeMapId().value().path();
            assertEquals(1, recipe.itemOutputs().size(), map);
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                recipe.itemOutputs().get(0).itemId(), map);
            assertEquals(1, recipe.fluidOutputs().size(), map);
            assertEquals("dye_flower_blue", recipe.fluidOutputs().get(0).fluidId().value().path(), map);
            assertEquals(map.equals("squeezer") ? 288L : 144L,
                recipe.fluidOutputs().get(0).amountMb(), "fluid amount for " + map);
            assertEquals(16L, recipe.durationTicks(), map);
        }
    }
}
