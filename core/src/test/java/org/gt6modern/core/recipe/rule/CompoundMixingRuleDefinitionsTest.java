// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompoundMixingRuleDefinitions} (zero test references): the Other53-105
 * compound-mixing family. Construction groups equal ratios, so ids are the sole per-call identity;
 * the test pins that identity, ordering and the two-input mixer shape. */
class CompoundMixingRuleDefinitionsTest {
    private static List<UniversalProcessingRecipe> all() {
        return CompoundMixingRuleDefinitions.all();
    }

    private static UniversalProcessingRecipe at(String lineSuffix) {
        return all().stream()
                .filter(recipe -> recipe.id().value().path().endsWith(lineSuffix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing compound row " + lineSuffix));
    }

    @Test
    void everyRowIsASortedUniqueTwoInputMixer() {
        List<UniversalProcessingRecipe> recipes = all();
        assertFalse(recipes.isEmpty());
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < recipes.size(); i++) {
            UniversalProcessingRecipe recipe = recipes.get(i);
            if (i > 0) {
                assertTrue(recipes.get(i - 1).id().value().path()
                        .compareTo(recipe.id().value().path()) < 0,
                        "rows must be sorted by recipe id");
            }
            assertTrue(ids.add(recipe.id().value().path()),
                    "duplicate recipe id: " + recipe.id().value().path());
            assertTrue(recipe.id().value().path().startsWith("f04/other/source_"),
                    recipe.id().value().path());
            assertEquals("mixer", recipe.recipeMapId().value().path());
            assertEquals(2, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(List.of(10000), recipe.outputChances());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.durationTicks() > 0, recipe.id().value().path());
            assertTrue(recipe.itemOutputs().get(0).itemCount() > 0);
        }
    }

    @Test
    void sourceLinesKeepTheirDurations() {
        assertEquals(64L, at("source_0053").durationTicks());
        assertEquals(16L, at("source_0062").durationTicks());
        assertEquals(80L, at("source_0056").durationTicks());
    }

    @Test
    void rowListIsImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }

    /** id|input1 form:material|count|input2 form:material|count|output|count|duration, one row per
     * generated recipe; ids keep the legacy source line plus the prefix loop suffix. */
    private static final List<String> EXPECTED = List.of(
        "0053|dust:copper|3|dust:tin|1|compound:0|36|64",
        "0054|dust:copper|3|dust:zinc|1|compound:1|36|64",
        "0055|dust:copper|3|dust:arsenic|1|compound:3|36|64",
        "0056|dust:arsenic_copper|4|dust:tin|1|compound:4|45|80",
        "0057|compound:3|36|dust:tin|1|compound:4|45|80",
        "0058|dust:bronze|4|dust:arsenic|1|compound:4|45|80",
        "0059|compound:0|36|dust:arsenic|1|compound:4|45|80",
        "0060|dust:brass|4|dust:bismuth|1|compound:2|45|80",
        "0061|compound:1|36|dust:bismuth|1|compound:2|45|80",
        "0062|dust_small:copper|3|dust_small:tin|1|compound:0|9|16",
        "0063|dust_small:copper|3|dust_small:zinc|1|compound:1|9|16",
        "0064|dust_small:copper|3|dust_small:arsenic|1|compound:3|9|16",
        "0065|dust_small:arsenic_copper|16|dust_small:tin|4|compound:4|45|80",
        "0066|compound:3|36|dust_small:tin|4|compound:4|45|80",
        "0067|dust_small:bronze|16|dust_small:arsenic|4|compound:4|45|80",
        "0068|compound:0|36|dust_small:arsenic|4|compound:4|45|80",
        "0069|dust_small:brass|16|dust_small:bismuth|4|compound:2|45|80",
        "0070|compound:1|36|dust_small:bismuth|4|compound:2|45|80",
        "0072/dust_tiny|dust_tiny:copper|27|dust:tin|1|compound:0|36|64",
        "0072/nugget|nugget:copper|27|dust:tin|1|compound:0|36|64",
        "0072/scrap_gt|scrap_gt:copper|27|dust:tin|1|compound:0|36|64",
        "0073/dust_tiny|dust_tiny:copper|27|dust:zinc|1|compound:1|36|64",
        "0073/nugget|nugget:copper|27|dust:zinc|1|compound:1|36|64",
        "0073/scrap_gt|scrap_gt:copper|27|dust:zinc|1|compound:1|36|64",
        "0074/dust_tiny|dust_tiny:copper|27|dust:arsenic|1|compound:3|36|64",
        "0074/nugget|nugget:copper|27|dust:arsenic|1|compound:3|36|64",
        "0074/scrap_gt|scrap_gt:copper|27|dust:arsenic|1|compound:3|36|64",
        "0075/dust_tiny|dust_tiny:arsenic_copper|36|dust:tin|1|compound:4|45|80",
        "0075/nugget|nugget:arsenic_copper|36|dust:tin|1|compound:4|45|80",
        "0075/scrap_gt|scrap_gt:arsenic_copper|36|dust:tin|1|compound:4|45|80",
        "0076/dust_tiny|dust_tiny:bronze|36|dust:arsenic|1|compound:4|45|80",
        "0076/nugget|nugget:bronze|36|dust:arsenic|1|compound:4|45|80",
        "0076/scrap_gt|scrap_gt:bronze|36|dust:arsenic|1|compound:4|45|80",
        "0077/dust_tiny|dust_tiny:brass|36|dust:bismuth|1|compound:2|45|80",
        "0077/nugget|nugget:brass|36|dust:bismuth|1|compound:2|45|80",
        "0077/scrap_gt|scrap_gt:brass|36|dust:bismuth|1|compound:2|45|80",
        "0078/dust_tiny|dust_tiny:copper|27|dust_small:tin|4|compound:0|36|64",
        "0078/nugget|nugget:copper|27|dust_small:tin|4|compound:0|36|64",
        "0078/scrap_gt|scrap_gt:copper|27|dust_small:tin|4|compound:0|36|64",
        "0079/dust_tiny|dust_tiny:copper|27|dust_small:zinc|4|compound:1|36|64",
        "0079/nugget|nugget:copper|27|dust_small:zinc|4|compound:1|36|64",
        "0079/scrap_gt|scrap_gt:copper|27|dust_small:zinc|4|compound:1|36|64",
        "0080/dust_tiny|dust_tiny:copper|27|dust_small:arsenic|4|compound:3|36|64",
        "0080/nugget|nugget:copper|27|dust_small:arsenic|4|compound:3|36|64",
        "0080/scrap_gt|scrap_gt:copper|27|dust_small:arsenic|4|compound:3|36|64",
        "0081/dust_tiny|dust_tiny:arsenic_copper|36|dust_small:tin|4|compound:4|45|80",
        "0081/nugget|nugget:arsenic_copper|36|dust_small:tin|4|compound:4|45|80",
        "0081/scrap_gt|scrap_gt:arsenic_copper|36|dust_small:tin|4|compound:4|45|80",
        "0082/dust_tiny|dust_tiny:bronze|36|dust_small:arsenic|4|compound:4|45|80",
        "0082/nugget|nugget:bronze|36|dust_small:arsenic|4|compound:4|45|80",
        "0082/scrap_gt|scrap_gt:bronze|36|dust_small:arsenic|4|compound:4|45|80",
        "0083/dust_tiny|dust_tiny:brass|36|dust_small:bismuth|4|compound:2|45|80",
        "0083/nugget|nugget:brass|36|dust_small:bismuth|4|compound:2|45|80",
        "0083/scrap_gt|scrap_gt:brass|36|dust_small:bismuth|4|compound:2|45|80",
        "0084/dust_tiny|dust:copper|1|dust_tiny:tin|3|compound:0|12|22",
        "0084/nugget|dust:copper|1|nugget:tin|3|compound:0|12|22",
        "0084/scrap_gt|dust:copper|1|scrap_gt:tin|3|compound:0|12|22",
        "0085/dust_tiny|dust:copper|1|dust_tiny:zinc|3|compound:1|12|22",
        "0085/nugget|dust:copper|1|nugget:zinc|3|compound:1|12|22",
        "0085/scrap_gt|dust:copper|1|scrap_gt:zinc|3|compound:1|12|22",
        "0086/dust_tiny|dust:copper|1|dust_tiny:arsenic|3|compound:3|12|22",
        "0086/nugget|dust:copper|1|nugget:arsenic|3|compound:3|12|22",
        "0086/scrap_gt|dust:copper|1|scrap_gt:arsenic|3|compound:3|12|22",
        "0087/dust_tiny|dust:arsenic_copper|4|dust_tiny:tin|9|compound:4|45|80",
        "0087/nugget|dust:arsenic_copper|4|nugget:tin|9|compound:4|45|80",
        "0087/scrap_gt|dust:arsenic_copper|4|scrap_gt:tin|9|compound:4|45|80",
        "0088/dust_tiny|dust:bronze|4|dust_tiny:arsenic|9|compound:4|45|80",
        "0088/nugget|dust:bronze|4|nugget:arsenic|9|compound:4|45|80",
        "0088/scrap_gt|dust:bronze|4|scrap_gt:arsenic|9|compound:4|45|80",
        "0089/dust_tiny|dust:brass|4|dust_tiny:bismuth|9|compound:2|45|80",
        "0089/nugget|dust:brass|4|nugget:bismuth|9|compound:2|45|80",
        "0089/scrap_gt|dust:brass|4|scrap_gt:bismuth|9|compound:2|45|80",
        "0090/dust_tiny|dust_small:copper|4|dust_tiny:tin|3|compound:0|12|22",
        "0090/nugget|dust_small:copper|4|nugget:tin|3|compound:0|12|22",
        "0090/scrap_gt|dust_small:copper|4|scrap_gt:tin|3|compound:0|12|22",
        "0091/dust_tiny|dust_small:copper|4|dust_tiny:zinc|3|compound:1|12|22",
        "0091/nugget|dust_small:copper|4|nugget:zinc|3|compound:1|12|22",
        "0091/scrap_gt|dust_small:copper|4|scrap_gt:zinc|3|compound:1|12|22",
        "0092/dust_tiny|dust_small:copper|4|dust_tiny:arsenic|3|compound:3|12|22",
        "0092/nugget|dust_small:copper|4|nugget:arsenic|3|compound:3|12|22",
        "0092/scrap_gt|dust_small:copper|4|scrap_gt:arsenic|3|compound:3|12|22",
        "0093/dust_tiny|dust_small:arsenic_copper|16|dust_tiny:tin|9|compound:4|45|80",
        "0093/nugget|dust_small:arsenic_copper|16|nugget:tin|9|compound:4|45|80",
        "0093/scrap_gt|dust_small:arsenic_copper|16|scrap_gt:tin|9|compound:4|45|80",
        "0094/dust_tiny|dust_small:bronze|16|dust_tiny:arsenic|9|compound:4|45|80",
        "0094/nugget|dust_small:bronze|16|nugget:arsenic|9|compound:4|45|80",
        "0094/scrap_gt|dust_small:bronze|16|scrap_gt:arsenic|9|compound:4|45|80",
        "0095/dust_tiny|dust_small:brass|16|dust_tiny:bismuth|9|compound:2|45|80",
        "0095/nugget|dust_small:brass|16|nugget:bismuth|9|compound:2|45|80",
        "0095/scrap_gt|dust_small:brass|16|scrap_gt:bismuth|9|compound:2|45|80",
        "0096/dust_tiny|compound:3|4|dust_tiny:tin|1|compound:4|5|10",
        "0096/nugget|compound:3|4|nugget:tin|1|compound:4|5|10",
        "0096/scrap_gt|compound:3|4|scrap_gt:tin|1|compound:4|5|10",
        "0097/dust_tiny|compound:0|4|dust_tiny:arsenic|1|compound:4|5|10",
        "0097/nugget|compound:0|4|nugget:arsenic|1|compound:4|5|10",
        "0097/scrap_gt|compound:0|4|scrap_gt:arsenic|1|compound:4|5|10",
        "0098/dust_tiny|compound:1|4|dust_tiny:bismuth|1|compound:2|5|10",
        "0098/nugget|compound:1|4|nugget:bismuth|1|compound:2|5|10",
        "0098/scrap_gt|compound:1|4|scrap_gt:bismuth|1|compound:2|5|10",
        "0100/dust_tiny/dust_tiny|dust_tiny:copper|3|dust_tiny:tin|1|compound:0|4|8",
        "0100/dust_tiny/nugget|dust_tiny:copper|3|nugget:tin|1|compound:0|4|8",
        "0100/dust_tiny/scrap_gt|dust_tiny:copper|3|scrap_gt:tin|1|compound:0|4|8",
        "0100/nugget/dust_tiny|nugget:copper|3|dust_tiny:tin|1|compound:0|4|8",
        "0100/nugget/nugget|nugget:copper|3|nugget:tin|1|compound:0|4|8",
        "0100/nugget/scrap_gt|nugget:copper|3|scrap_gt:tin|1|compound:0|4|8",
        "0100/scrap_gt/dust_tiny|scrap_gt:copper|3|dust_tiny:tin|1|compound:0|4|8",
        "0100/scrap_gt/nugget|scrap_gt:copper|3|nugget:tin|1|compound:0|4|8",
        "0100/scrap_gt/scrap_gt|scrap_gt:copper|3|scrap_gt:tin|1|compound:0|4|8",
        "0101/dust_tiny/dust_tiny|dust_tiny:copper|3|dust_tiny:zinc|1|compound:1|4|8",
        "0101/dust_tiny/nugget|dust_tiny:copper|3|nugget:zinc|1|compound:1|4|8",
        "0101/dust_tiny/scrap_gt|dust_tiny:copper|3|scrap_gt:zinc|1|compound:1|4|8",
        "0101/nugget/dust_tiny|nugget:copper|3|dust_tiny:zinc|1|compound:1|4|8",
        "0101/nugget/nugget|nugget:copper|3|nugget:zinc|1|compound:1|4|8",
        "0101/nugget/scrap_gt|nugget:copper|3|scrap_gt:zinc|1|compound:1|4|8",
        "0101/scrap_gt/dust_tiny|scrap_gt:copper|3|dust_tiny:zinc|1|compound:1|4|8",
        "0101/scrap_gt/nugget|scrap_gt:copper|3|nugget:zinc|1|compound:1|4|8",
        "0101/scrap_gt/scrap_gt|scrap_gt:copper|3|scrap_gt:zinc|1|compound:1|4|8",
        "0102/dust_tiny/dust_tiny|dust_tiny:copper|3|dust_tiny:arsenic|1|compound:3|4|8",
        "0102/dust_tiny/nugget|dust_tiny:copper|3|nugget:arsenic|1|compound:3|4|8",
        "0102/dust_tiny/scrap_gt|dust_tiny:copper|3|scrap_gt:arsenic|1|compound:3|4|8",
        "0102/nugget/dust_tiny|nugget:copper|3|dust_tiny:arsenic|1|compound:3|4|8",
        "0102/nugget/nugget|nugget:copper|3|nugget:arsenic|1|compound:3|4|8",
        "0102/nugget/scrap_gt|nugget:copper|3|scrap_gt:arsenic|1|compound:3|4|8",
        "0102/scrap_gt/dust_tiny|scrap_gt:copper|3|dust_tiny:arsenic|1|compound:3|4|8",
        "0102/scrap_gt/nugget|scrap_gt:copper|3|nugget:arsenic|1|compound:3|4|8",
        "0102/scrap_gt/scrap_gt|scrap_gt:copper|3|scrap_gt:arsenic|1|compound:3|4|8",
        "0103/dust_tiny/dust_tiny|dust_tiny:arsenic_copper|4|dust_tiny:tin|1|compound:4|5|10",
        "0103/dust_tiny/nugget|dust_tiny:arsenic_copper|4|nugget:tin|1|compound:4|5|10",
        "0103/dust_tiny/scrap_gt|dust_tiny:arsenic_copper|4|scrap_gt:tin|1|compound:4|5|10",
        "0103/nugget/dust_tiny|nugget:arsenic_copper|4|dust_tiny:tin|1|compound:4|5|10",
        "0103/nugget/nugget|nugget:arsenic_copper|4|nugget:tin|1|compound:4|5|10",
        "0103/nugget/scrap_gt|nugget:arsenic_copper|4|scrap_gt:tin|1|compound:4|5|10",
        "0103/scrap_gt/dust_tiny|scrap_gt:arsenic_copper|4|dust_tiny:tin|1|compound:4|5|10",
        "0103/scrap_gt/nugget|scrap_gt:arsenic_copper|4|nugget:tin|1|compound:4|5|10",
        "0103/scrap_gt/scrap_gt|scrap_gt:arsenic_copper|4|scrap_gt:tin|1|compound:4|5|10",
        "0104/dust_tiny/dust_tiny|dust_tiny:bronze|4|dust_tiny:arsenic|1|compound:4|5|10",
        "0104/dust_tiny/nugget|dust_tiny:bronze|4|nugget:arsenic|1|compound:4|5|10",
        "0104/dust_tiny/scrap_gt|dust_tiny:bronze|4|scrap_gt:arsenic|1|compound:4|5|10",
        "0104/nugget/dust_tiny|nugget:bronze|4|dust_tiny:arsenic|1|compound:4|5|10",
        "0104/nugget/nugget|nugget:bronze|4|nugget:arsenic|1|compound:4|5|10",
        "0104/nugget/scrap_gt|nugget:bronze|4|scrap_gt:arsenic|1|compound:4|5|10",
        "0104/scrap_gt/dust_tiny|scrap_gt:bronze|4|dust_tiny:arsenic|1|compound:4|5|10",
        "0104/scrap_gt/nugget|scrap_gt:bronze|4|nugget:arsenic|1|compound:4|5|10",
        "0104/scrap_gt/scrap_gt|scrap_gt:bronze|4|scrap_gt:arsenic|1|compound:4|5|10",
        "0105/dust_tiny/dust_tiny|dust_tiny:brass|4|dust_tiny:bismuth|1|compound:2|5|10",
        "0105/dust_tiny/nugget|dust_tiny:brass|4|nugget:bismuth|1|compound:2|5|10",
        "0105/dust_tiny/scrap_gt|dust_tiny:brass|4|scrap_gt:bismuth|1|compound:2|5|10",
        "0105/nugget/dust_tiny|nugget:brass|4|dust_tiny:bismuth|1|compound:2|5|10",
        "0105/nugget/nugget|nugget:brass|4|nugget:bismuth|1|compound:2|5|10",
        "0105/nugget/scrap_gt|nugget:brass|4|scrap_gt:bismuth|1|compound:2|5|10",
        "0105/scrap_gt/dust_tiny|scrap_gt:brass|4|dust_tiny:bismuth|1|compound:2|5|10",
        "0105/scrap_gt/nugget|scrap_gt:brass|4|nugget:bismuth|1|compound:2|5|10",
        "0105/scrap_gt/scrap_gt|scrap_gt:brass|4|scrap_gt:bismuth|1|compound:2|5|10"
        );

    @Test
    void everyRecipeMatchesTheGoldenTable() {
        var actual = new java.util.TreeMap<String, UniversalProcessingRecipe>();
        for (UniversalProcessingRecipe recipe : all()) {
            actual.put(recipe.id().value().path().replace("f04/other/source_", ""), recipe);
        }
        Set<String> expectedIds = new java.util.TreeSet<>();
        for (String row : EXPECTED) expectedIds.add(row.split("\\|", -1)[0]);
        assertEquals(expectedIds, actual.keySet(), "the generated recipe id set must not drift");

        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            UniversalProcessingRecipe recipe = actual.get(cells[0]);
            String where = "recipe " + cells[0];
            assertEquals(cells[1], describe(recipe.itemInputs().get(0)), "input 1 at " + where);
            assertEquals(Long.parseLong(cells[2]), recipe.itemInputs().get(0).itemCount(),
                "input 1 count at " + where);
            assertEquals(cells[3], describe(recipe.itemInputs().get(1)), "input 2 at " + where);
            assertEquals(Long.parseLong(cells[4]), recipe.itemInputs().get(1).itemCount(),
                "input 2 count at " + where);
            assertEquals(cells[5], recipe.itemOutputs().get(0).itemId().path()
                .replace("standalone_multi_item_random_tools_", "compound:"),
                "output at " + where);
            assertEquals(Long.parseLong(cells[6]), recipe.itemOutputs().get(0).itemCount(),
                "output count at " + where);
            assertEquals(Long.parseLong(cells[7]), recipe.durationTicks(), "duration at " + where);
        }
    }

    @Test
    void everyRecipeIsAKineticMixerAtSixteenPerTick() {
        for (UniversalProcessingRecipe recipe : all()) {
            String where = recipe.id().value().path();
            assertEquals(RecipeMapId.gt6Modern("mixer"), recipe.recipeMapId(), where);
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, recipe.energy().energyType(), where);
            assertEquals(16L, recipe.energy().unitsPerTick(), where);
            assertEquals(List.of(10000), recipe.outputChances(), where);
            assertEquals(2, recipe.itemInputs().size(), where);
            assertEquals(1, recipe.itemOutputs().size(), where);
        }
    }

    private static String describe(RecipeIngredient ingredient) {
        assertTrue(ingredient.selector() instanceof RecipeItemSelector.Item,
            "expected an item selector");
        var item = (RecipeItemSelector.Item) ingredient.selector();
        String path = item.itemId().path();
        if (path.startsWith("standalone_multi_item_random_tools_")) {
            return "compound:" + path.replace("standalone_multi_item_random_tools_", "");
        }
        String form = path.replace("form_", "");
        String material = item.components().getOrDefault(NamespacedId.parse("gt6modern:material_id"),
            "gt6modern:").replace("\"", "").replace("gt6modern:", "");
        return form + ":" + material;
    }
}
