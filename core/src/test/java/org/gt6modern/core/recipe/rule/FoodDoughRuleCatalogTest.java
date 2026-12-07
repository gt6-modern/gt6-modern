// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodDoughRuleCatalog} (zero test references): the Food139-152
 * item-listener dough rows, driven through the real registration path. */
class FoodDoughRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String tagName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_dough_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(tagName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodDoughRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing dough row " + marker));
    }

    @Test
    void doughIsDrivenIntoTheRollingMillRing() {
        var recipes = run("foodDough");
        assertFalse(recipes.isEmpty());
        UniversalProcessingRecipe rolling = at(recipes, "f05_food_l139");
        assertEquals(StarterRecipeMaps.ROLLING_MILL, rolling.recipeMapId());
        assertEquals(1, rolling.itemInputs().size());
        assertEquals(1, rolling.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_4000"),
                rolling.itemOutputs().get(0).itemId());
        assertEquals(1L, rolling.itemOutputs().get(0).itemCount());
        assertEquals(List.of(10000), rolling.outputChances());
        assertEquals(16L, rolling.durationTicks());
        assertEquals(16L, rolling.energy().unitsPerTick());
    }

    @Test
    void pressRowsCarryTheirPhysicalMoldAndStackSize() {
        var recipes = run("foodDough");
        UniversalProcessingRecipe press2 = at(recipes, "f05_food_l147");
        assertEquals(StarterRecipeMaps.PRESS, press2.recipeMapId());
        assertEquals(2, press2.itemInputs().size(), "two dough plus one physical mold");
        assertEquals(32L, press2.durationTicks());
        assertEquals(2L, press2.itemInputs().get(0).itemCount(), "two dough units");
        assertEquals(new RecipeItemSelector.Item(NamespacedId.parse(
                "gt6modern:standalone_multi_item_technological_10802"), Map.of()),
                press2.itemInputs().get(1).selector(), "physical mold 10802");
        assertEquals(0L, press2.itemInputs().get(1).itemCount(), "the mold is not consumed");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_6000"),
                press2.itemOutputs().get(0).itemId());
        assertEquals(16L, press2.energy().unitsPerTick());
    }

    @Test
    void otherDoughNameIsNotDrivenByTheDoughTag() {
        var sugarDoughRecipes = run("foodSugarDough");
        assertTrue(sugarDoughRecipes.keySet().stream()
                .noneMatch(id -> id.value().path().contains("f05_food_l139")),
                "foodSugarDough must not trigger the plain dough rolling-mill row");
    }

    /** line|registering tag|map path|input count|extra kind|extra form/id|extra count|output meta
     * |output count|ticks|energy family. */
    private static final List<String> ROWS = List.of(
        "139|foodDough|rolling_mill|1|none|||4000|1|16|rotation",
        "140|foodDough|mixer|1|sugar|gem_chipped|4|32001|2|16|electricity",
        "141|foodDough|mixer|1|sugar|-|1|32001|2|16|electricity",
        "142|foodDough|mixer|1|cocoa|-|1|32002|1|16|electricity",
        "143|foodDough|mixer|1|chocolate|-|1|32002|2|16|electricity",
        "146|foodDough|press|1|mold|10801||5000|1|16|push",
        "147|foodDough|press|2|mold|10802||6000|1|32|push",
        "148|foodDough|press|3|mold|10803||7000|1|48|push",
        "149|foodDough|press|4|mold|10805||14000|1|64|push",
        "152|foodSugarDough|press|4|mold|10804||3000|1|64|push"
        );

    @Test
    void everyRowProducesItsExactRecipe() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            int line = Integer.parseInt(cells[0]);
            String where = cells[0] + " (" + cells[1] + ")";
            var recipes = run(cells[1]);
            var recipe = recipes.values().stream()
                .filter(candidate -> candidate.id().value().path().contains("_l" + line + "_"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing dough row " + where));
            assertEquals(cells[2], recipe.recipeMapId().value().path(), "map for " + where);
            int inputCount = Integer.parseInt(cells[3]);
            assertEquals(cells[4].equals("none") ? 1 : 2, recipe.itemInputs().size(),
                "input count for " + where);
            assertEquals((long) inputCount, recipe.itemInputs().get(0).itemCount(),
                "registering input quantity for " + where);
            if (!cells[4].equals("none")) {
                var extra = (org.gt6modern.core.recipe.RecipeItemSelector.Item)
                    recipe.itemInputs().get(1).selector();
                if (cells[4].equals("mold")) {
                    assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + cells[5]),
                        extra.itemId(), "mold identity for " + where);
                    assertEquals(0L, recipe.itemInputs().get(1).itemCount(),
                        "the mold is nonconsuming for " + where);
                } else {
                    String token = cells[4];
                    boolean named = extra.itemId().path().contains(token)
                        || extra.components().values().stream().anyMatch(value -> value.contains(token));
                    assertTrue(named, "extra identity for " + where + ": " + extra);
                    if (!cells[5].isEmpty() && !cells[5].equals("-")) {
                        assertEquals("form_" + cells[5], extra.itemId().path(),
                            "extra form for " + where);
                    }
                    assertEquals(Long.parseLong(cells[6]), recipe.itemInputs().get(1).itemCount(),
                        "extra quantity for " + where);
                }
            }
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + cells[7]),
                recipe.itemOutputs().get(0).itemId(), "output identity for " + where);
            assertEquals(Long.parseLong(cells[8]), recipe.itemOutputs().get(0).itemCount(),
                "output count for " + where);
            assertEquals(Long.parseLong(cells[9]), recipe.durationTicks(), "duration for " + where);
            assertEquals(16L, recipe.energy().unitsPerTick(), "energy rate for " + where);
            String family = cells[10];
            var expectedType = switch (family) {
                case "rotation" -> org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION;
                case "push" -> org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH;
                default -> org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY;
            };
            assertEquals(expectedType, recipe.energy().energyType(), "energy family for " + where);
        }
    }
}
