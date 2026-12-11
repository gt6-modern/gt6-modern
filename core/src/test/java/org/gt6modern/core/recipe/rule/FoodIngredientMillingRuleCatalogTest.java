// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodIngredientMillingRuleCatalog}: both ingredient rows
 * (Food125/126 vanilla, Food132/133 cheese) and every branch of the DUST_BASED prefix guard. */
class FoodIngredientMillingRuleCatalogTest {
    /** tag|material|shredder line|mortar line. */
    private static final List<String> ROWS = List.of(
        "foodVanilla|vanilla|125|126",
        "foodCheese|cheese|132|133"
        );

    private static RecipeItemStack registration(String itemId, String tagName, NamespacedId... extraTags) {
        var tags = new java.util.HashSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(tagName));
        return new RecipeItemStack(NamespacedId.parse(itemId), 1,
                tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodIngredientMillingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes,
                                                   RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map)).findFirst()
            .orElseThrow(() -> new AssertionError("missing recipe on " + map));
    }

    @Test
    void everyIngredientRowProducesItsExactPair() {
        for (String row : ROWS) {
            String[] cells = row.split("\\|", -1);
            String stackId = "gt6modern:custom_" + cells[0].toLowerCase(java.util.Locale.ROOT) + "_item";
            var recipes = run(registration(stackId, cells[0]));
            String where = cells[0];
            assertEquals(2, recipes.size(), where);

            var shredder = onMap(recipes, StarterRecipeMaps.SHREDDER);
            assertTrue(shredder.id().value().path().contains("f05_food_l" + cells[2] + "_"),
                where + " shredder line");
            assertEquals(NamespacedId.parse(stackId),
                ((RecipeItemSelector.Item) shredder.itemInputs().get(0).selector()).itemId(), where);
            assertEquals(1L, shredder.itemInputs().get(0).itemCount(), where);
            var dust = FoodMaterialItems.resolve(MaterialId.gt6Modern(cells[1]), "dust", 1).orElseThrow();
            assertEquals(dust.itemId(), shredder.itemOutputs().get(0).itemId(), where + " dust id");
            assertEquals(dust.components(), shredder.itemOutputs().get(0).components(),
                where + " dust material");
            assertEquals(1L, shredder.itemOutputs().get(0).itemCount(), where + " shredder count");
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, shredder.energy().energyType(), where);

            var mortar = onMap(recipes, StarterRecipeMaps.MORTAR);
            assertTrue(mortar.id().value().path().contains("f05_food_l" + cells[3] + "_"),
                where + " mortar line");
            var small = FoodMaterialItems.resolve(MaterialId.gt6Modern(cells[1]), "dust_small", 1)
                .orElseThrow();
            assertEquals(small.itemId(), mortar.itemOutputs().get(0).itemId(), where + " mortar dust");
            assertEquals(small.components(), mortar.itemOutputs().get(0).components(),
                where + " mortar material");
            assertEquals(2L, mortar.itemOutputs().get(0).itemCount(),
                where + " mortar count: half a unit is two small dusts");
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, mortar.energy().energyType(), where);

            for (var recipe : List.of(shredder, mortar)) {
                assertEquals(1, recipe.itemOutputs().size(), where);
                assertEquals(List.of(10000), recipe.outputChances(), where);
                assertEquals(16L, recipe.durationTicks(), where);
                assertEquals(16L, recipe.energy().unitsPerTick(), where);
            }
        }
    }

    @Test
    void everyNativeDustIsSkipped() {
        for (String path : List.of("sugar", "redstone", "gunpowder", "glowstone_dust", "blaze_powder")) {
            assertEquals(0, run(registration("minecraft:" + path, "foodVanilla")).size(), path);
            assertEquals(0, run(registration("minecraft:" + path, "foodCheese")).size(), path);
        }
    }

    @Test
    void dustShapedItemsAndTagsAndMaterialFormsAreSkipped() {
        assertEquals(0, run(registration("gt6modern:form_dust", "foodVanilla")).size(),
            "gt6modern:form_dust item");

        // The five legacy DUST_BASED forms, listed literally: deriving them from the catalog would
        // let a wrong or missing form pass, because production filters the same catalog.
        List<String> dustForms = List.of("block_dust", "dust", "dust_div72", "dust_small", "dust_tiny");
        for (String form : dustForms) {
            assertEquals(0, run(registration("gt6modern:custom_tagged_item", "foodVanilla",
                NamespacedId.parse("gt6modern:forms/" + form))).size(),
                "forms/" + form + " tag");
        }

        var variant = new MaterialFormVariant(
            org.gt6modern.core.material.StarterMaterials.createRegistry()
                .require(org.gt6modern.core.material.StarterMaterials.createRegistry().values()
                    .iterator().next().id()),
            org.gt6modern.core.form.StarterMaterialForms.createRegistry()
                .require(org.gt6modern.core.form.MaterialFormId.gt6Modern("dust")));
        var withForm = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_form_item"), 1,
            Set.of(FoodCropRuleCatalog.tag("foodVanilla")), Map.of(), RecipeComponentPatch.EMPTY,
            Optional.of(variant));
        assertEquals(0, run(withForm).size(), "materialForm-backed dust must be skipped");
    }
}
