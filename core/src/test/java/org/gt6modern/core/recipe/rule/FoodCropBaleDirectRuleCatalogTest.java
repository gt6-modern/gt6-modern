// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropBaleDirectRuleCatalog} (zero test references): the Crops
 * L166-249 grain-bale Shredder and Drying pairs, driven through the real registration listener. */
class FoodCropBaleDirectRuleCatalogTest {
    private static RecipeItemStack baleRice() {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:bale_rice"), 1,
                Set.of(FoodCropRuleCatalog.tag("baleRice")), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run() {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropBaleDirectRuleCatalog.append(List.of(baleRice()), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes, RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map))
                .findFirst().orElseThrow(() -> new AssertionError("missing " + map));
    }

    @Test
    void baleRiceYieldsTheShredderAndDryingPair() {
        var recipes = run();
        assertEquals(2, recipes.size());
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l166_")));
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l167_")));
    }

    @Test
    void shredderKeepsDustAndGrassOutputs() {
        var shredder = onMap(run(), StarterRecipeMaps.SHREDDER);
        assertEquals(1, shredder.itemInputs().size());
        assertEquals(2, shredder.itemOutputs().size(), "nine dust plus nine food_12000");
        assertEquals(List.of(10000, 10000), shredder.outputChances());
        var expectedDust = FoodMaterialItems.resolve(MaterialId.gt6Modern("rice"), "dust", 9).orElseThrow();
        assertEquals(expectedDust.itemId(), shredder.itemOutputs().get(0).itemId());
        assertEquals(expectedDust.components(), shredder.itemOutputs().get(0).components());
        assertEquals(9L, shredder.itemOutputs().get(0).itemCount(), "nine rice dust");
        assertEquals(144L, shredder.durationTicks());
        assertEquals(16L, shredder.energy().unitsPerTick());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12000"),
                shredder.itemOutputs().get(1).itemId());
        assertEquals(9L, shredder.itemOutputs().get(1).itemCount());
    }

    @Test
    void dryingKeepsBaleVariantDistilledWaterAndHeat() {
        var drying = onMap(run(), StarterRecipeMaps.DRYING);
        assertEquals(1, drying.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:bale_grass"), drying.itemOutputs().get(0).itemId());
        assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}"),
                drying.itemOutputs().get(0).components());
        assertEquals(List.of(10000), drying.outputChances());
        assertEquals(1, drying.fluidOutputs().size());
        assertEquals(FluidId.gt6Modern("distilled_water"), drying.fluidOutputs().get(0).fluidId());
        assertEquals(180L, drying.fluidOutputs().get(0).amountMb());
        assertEquals(360L, drying.durationTicks());
        assertEquals(16L, drying.energy().unitsPerTick());
    }

    /** name|material|grass food|shred line|dry line|dry ticks|distilled-water mB. */
    private static final List<String> EXPECTED = List.of(
        "baleRice|rice|12000|166|167|360|180",
        "baleOats|oat|12000|182|183|360|180",
        "baleAbyssalOats|abyssal_oat|12001|200|201|90|45",
        "baleBarley|barley|12000|216|217|360|180",
        "baleRye|rye|12000|232|233|360|180",
        "baleWheat|wheat|12000|248|249|360|180"
        );

    @Test
    void everyBaleRowProducesItsExactShredderAndDryingPair() {
        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            String name = cells[0];
            var stack = new RecipeItemStack(
                NamespacedId.parse("gt6modern:probe_" + name.toLowerCase(java.util.Locale.ROOT)), 1,
                Set.of(FoodCropRuleCatalog.tag(name)), Map.of(), RecipeComponentPatch.EMPTY,
                Optional.empty());
            Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
            Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
            FoodCropBaleDirectRuleCatalog.append(List.of(stack), recipes, sources);
            String where = name;
            assertEquals(2, recipes.size(), where);
            assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path()
                .contains("f05_crop_l" + cells[3] + "_")), where + " shredder line");
            assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path()
                .contains("f05_crop_l" + cells[4] + "_")), where + " drying line");

            var shredder = onMap(recipes, StarterRecipeMaps.SHREDDER);
            assertEquals(1, shredder.itemInputs().size(), where);
            assertEquals(stack.itemId(), ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
                shredder.itemInputs().get(0).selector()).itemId(), where + " input id");
            assertEquals(1L, shredder.itemInputs().get(0).itemCount(), where + " input count");
            var dust = FoodMaterialItems.resolve(MaterialId.gt6Modern(cells[1]), "dust", 9).orElseThrow();
            assertEquals(dust.itemId(), shredder.itemOutputs().get(0).itemId(), where + " dust id");
            assertEquals(dust.components(), shredder.itemOutputs().get(0).components(), where + " dust material");
            assertEquals(9L, shredder.itemOutputs().get(0).itemCount(), where + " dust count");
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + cells[2]),
                shredder.itemOutputs().get(1).itemId(), where + " grass food");
            assertEquals(9L, shredder.itemOutputs().get(1).itemCount(), where + " grass count");
            assertEquals(List.of(10000, 10000), shredder.outputChances(), where);
            assertEquals(144L, shredder.durationTicks(), where);
            assertEquals(16L, shredder.energy().unitsPerTick(), where);

            var drying = onMap(recipes, StarterRecipeMaps.DRYING);
            assertEquals(NamespacedId.parse("gt6modern:bale_grass"),
                drying.itemOutputs().get(0).itemId(), where + " drying output");
            assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"),
                "{\"variant\":\"1\"}"), drying.itemOutputs().get(0).components(),
                where + " drying variant");
            assertEquals(FluidId.gt6Modern("distilled_water"),
                drying.fluidOutputs().get(0).fluidId(), where + " fluid");
            assertEquals(Long.parseLong(cells[6]), drying.fluidOutputs().get(0).amountMb(),
                where + " fluid amount");
            assertEquals(Long.parseLong(cells[5]), drying.durationTicks(), where + " drying duration");
            assertEquals(16L, drying.energy().unitsPerTick(), where);
        }
    }
}
