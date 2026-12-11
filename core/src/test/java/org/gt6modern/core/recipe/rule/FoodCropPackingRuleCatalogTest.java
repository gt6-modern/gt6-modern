// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropPackingRuleCatalog} (zero test references): the twenty Crops
 * compact/unpack calls, driven through the real registration listeners. */
class FoodCropPackingRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, String legacyName, NamespacedId... extraTags) {
        var tags = new java.util.HashSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(legacyName));
        return new RecipeItemStack(NamespacedId.parse(itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropPackingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes, RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map))
                .findFirst().orElseThrow(() -> new AssertionError("missing " + map));
    }

    @Test
    void packingProducesBoxinatorAndCompressorWithBaleOutput() {
        var recipes = run(registration("gt6modern:crop_rice_item", "cropRice"));
        assertEquals(2, recipes.size(), "a pack row feeds both Boxinator and Compressor");
        for (var recipe : recipes.values()) {
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:bale_crop"), recipe.itemOutputs().get(0).itemId());
            assertEquals(1L, recipe.itemOutputs().get(0).itemCount());
            assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"3\"}"),
                    recipe.itemOutputs().get(0).components());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.id().value().path().contains("f05_crop_l163_"), recipe.id().value().path());
        }
        assertEquals(9, onMap(recipes, StarterRecipeMaps.BOXINATOR).selector());
        assertEquals(0, onMap(recipes, StarterRecipeMaps.COMPRESSOR).selector());
    }

    @Test
    void unpackingProducesOnlyUnboxinatorWithNineFood() {
        var recipes = run(registration("gt6modern:bale_grass", "baleGrass"));
        assertEquals(1, recipes.size());
        var recipe = onMap(recipes, StarterRecipeMaps.UNBOXINATOR);
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12000"),
                recipe.itemOutputs().get(0).itemId());
        assertEquals(9L, recipe.itemOutputs().get(0).itemCount());
        assertEquals(0, recipe.selector());
        assertEquals(16L, recipe.durationTicks());
    }

    @Test
    void dustTaggedPackingInputsAreSkipped() {
        var recipes = run(registration("gt6modern:crop_rice_dust", "cropRice",
                NamespacedId.parse("gt6modern:forms/dust")));
        assertEquals(0, recipes.size());
    }

    /** line|legacy name|packing (1) or unpacking (0)|output item|output count|bale variant. */
    private static final List<String> ROWS = List.of(
        "89|baleGrassRotten|0|gt6modern:standalone_multi_item_food_12003|9|",
        "100|baleGrassMoldy|0|gt6modern:standalone_multi_item_food_12002|9|",
        "111|baleGrassDry|0|gt6modern:standalone_multi_item_food_12001|9|",
        "123|baleGrass|0|gt6modern:standalone_multi_item_food_12000|9|",
        "127|itemGrassRotten|1|gt6modern:bale_grass|1|3",
        "131|itemGrassMoldy|1|gt6modern:bale_grass|1|2",
        "135|itemGrassDry|1|gt6modern:bale_grass|1|1",
        "140|itemGrass|1|gt6modern:bale_grass|1|0",
        "163|cropRice|1|gt6modern:bale_crop|1|3",
        "169|baleRice|0|gt6modern:standalone_multi_item_food_12007|9|",
        "179|cropOats|1|gt6modern:bale_crop|1|1",
        "185|baleOats|0|gt6modern:standalone_multi_item_food_12005|9|",
        "196|cropAbyssalOats|1|gt6modern:bale_grass|1|1",
        "203|baleAbyssalOats|0|gt6modern:standalone_multi_item_food_12001|9|",
        "213|cropBarley|1|gt6modern:bale_crop|1|2",
        "219|baleBarley|0|gt6modern:standalone_multi_item_food_12006|9|",
        "229|cropRye|1|gt6modern:bale_crop|1|0",
        "235|baleRye|0|gt6modern:standalone_multi_item_food_12004|9|",
        "245|cropWheat|1|minecraft:hay_block|1|",
        "251|baleWheat|0|minecraft:wheat|9|"
        );

    @Test
    void everyRowProducesItsExactCompactOrUnpackRecipes() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            int line = Integer.parseInt(cells[0]);
            boolean packing = cells[2].equals("1");
            String where = cells[1] + " (L" + line + ")";
            var recipes = run(registration("gt6modern:probe_" + cells[0], cells[1]));
            assertEquals(packing ? 2 : 1, recipes.size(), "recipe count for " + where);

            for (var recipe : recipes.values()) {
                assertTrue(recipe.id().value().path().contains("_l" + line + "_ ".trim()),
                    "line in id for " + where + ": " + recipe.id().value().path());
                long expectedInputCount = packing ? 9L : 1L;
                assertEquals(1, recipe.itemInputs().size(), "single input for " + where);
                assertEquals(expectedInputCount, recipe.itemInputs().get(0).itemCount(),
                    "input count for " + where);
                assertEquals(1, recipe.itemOutputs().size(), "single output for " + where);
                assertEquals(NamespacedId.parse(cells[3]), recipe.itemOutputs().get(0).itemId(),
                    "output identity for " + where);
                assertEquals(Long.parseLong(cells[4]), recipe.itemOutputs().get(0).itemCount(),
                    "output count for " + where);
                assertEquals(16L, recipe.energy().unitsPerTick(), "energy rate for " + where);
                assertEquals(16L, recipe.durationTicks(), "duration for " + where);
                if (!cells[5].isEmpty()) {
                    assertTrue(recipe.itemOutputs().get(0).components().values().stream()
                            .anyMatch(value -> value.contains(cells[5])),
                        "bale variant " + cells[5] + " for " + where + ": "
                            + recipe.itemOutputs().get(0).components());
                }
            }

            if (packing) {
                var boxinator = onMap(recipes, RecipeMapId.gt6Modern("boxinator"));
                var compressor = onMap(recipes, RecipeMapId.gt6Modern("compressor"));
                assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                    boxinator.energy().energyType(), "boxinator energy type for " + where);
                assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH,
                    compressor.energy().energyType(), "compressor energy type for " + where);
                assertEquals(List.of(10000), boxinator.outputChances(), where);
            } else {
                var unboxinator = onMap(recipes, RecipeMapId.gt6Modern("unboxinator"));
                assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                    unboxinator.energy().energyType(), "unboxinator energy type for " + where);
            }
        }
    }

    @Test
    void dustGuardsRejectBothTagAndFormIdentities() {
        for (String name : new String[] {"cropRice", "cropOats", "cropBarley", "cropRye", "cropWheat",
                "cropAbyssalOats"}) {
            assertEquals(0, run(registration("gt6modern:dust_tag", name,
                    NamespacedId.parse("gt6modern:forms/dust"))).size(),
                "forms/dust tag must be rejected for " + name);
            assertEquals(0, run(registration("gt6modern:form_dust", name)).size(),
                "the form_dust item id must be rejected for " + name);
        }
        for (String name : new String[] {"itemGrass", "itemGrassDry", "itemGrassMoldy", "itemGrassRotten"}) {
            assertEquals(2, run(registration("gt6modern:probe_grass", name)).size(),
                "unguarded grass pack rows must still fire for " + name);
        }
    }
}
