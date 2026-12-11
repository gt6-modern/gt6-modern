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
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropMillingRuleCatalog} (zero test references): the crop
 * mortarize listeners, exercised through the rice pair. One `cropRice`-tagged registration drives
 * the L161 mortar/shredder pair out of the eight calls; the other rows need their own registrations. */
class FoodCropMillingRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, Set<NamespacedId> extraTags, String cropTag) {
        var tags = new java.util.TreeSet<>(extraTags);
        tags.add(FoodCropRuleCatalog.tag(cropTag));
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropMillingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void riceCropProducesAMortarAndShredderPair() {
        var recipes = run(registration("crop_rice_item", Set.of(), "cropRice"));
        assertEquals(2, recipes.size(), "one crop row yields the mortar and shredder pair");
        long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
        long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
        assertEquals(1, mortars);
        assertEquals(1, shredders);
    }

    @Test
    void pairKeepsLineDurationKineticsAndBothOutputs() {
        var recipes = run(registration("crop_rice_item", Set.of(), "cropRice"));
        for (UniversalProcessingRecipe recipe : recipes.values()) {
            assertTrue(recipe.id().value().path().contains("f05_crop_l161_"), recipe.id().value().path());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(64L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertEquals(2, recipe.itemOutputs().size(), "dust plus the 12000 grass byproduct");
            assertEquals(List.of(10000, 10000), recipe.outputChances());
            assertTrue(recipe.itemOutputs().stream().anyMatch(output ->
                    output.itemId().equals(NamespacedId.parse(
                        "gt6modern:standalone_multi_item_food_12000"))),
                    "missing grass byproduct");
        }
    }

    @Test
    void dustTaggedRegistrationIsSkippedByTheGuard() {
        var recipes = run(registration("crop_rice_dust", Set.of(NamespacedId.parse("gt6modern:forms/dust")), "cropRice"));
        assertEquals(0, recipes.size(), "the dust guard must not mortarize dust inputs");
    }

    /** line|tag|dust material|grass byproduct meta (0 = none)|dust-guarded. */
    private static final List<String> ROWS = List.of(
        "161|cropRice|rice|12000|1",
        "161|cropWildRice|rice|12000|1",
        "177|cropOats|oat|12000|1",
        "194|cropAbyssalOats|abyssal_oat|12001|1",
        "211|cropBarley|barley|12000|1",
        "227|cropRye|rye|12000|1",
        "243|cropWheat|wheat|12000|1",
        "457|cropCorn|corn|0|0",
        "464|cropDevilishMaize|corn|0|0");

    @Test
    void everyRowAndAliasProducesItsExactMortarAndShredderPair() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            int line = Integer.parseInt(cells[0]);
            String where = cells[1] + " (L" + line + ")";
            var recipes = run(registration("crop_item_" + line, Set.of(), cells[1]));
            assertEquals(2, recipes.size(), "one mortar and one shredder for " + where);
            long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
            long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
            assertEquals(1, mortars, "mortar count for " + where);
            assertEquals(1, shredders, "shredder count for " + where);
            for (UniversalProcessingRecipe recipe : recipes.values()) {
                String path = recipe.id().value().path();
                assertTrue(path.contains("f05_crop_l" + line + "_"), "line in id for " + where + ": " + path);
                assertEquals(1, recipe.itemInputs().size(), "input count for " + where);
                assertEquals(64L, recipe.durationTicks(), "duration for " + where);
                assertEquals(16L, recipe.energy().unitsPerTick(), "energy for " + where);
                int grass = Integer.parseInt(cells[3]);
                assertEquals(grass == 0 ? 1 : 2, recipe.itemOutputs().size(),
                    "output count for " + where);
                assertTrue(recipe.itemOutputs().get(0).components()
                        .getOrDefault(NamespacedId.parse("gt6modern:material_id"), "")
                        .contains(cells[2]),
                    "dust material for " + where + ": " + recipe.itemOutputs().get(0));
                if (grass != 0) {
                    assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + grass),
                        recipe.itemOutputs().get(1).itemId(), "grass byproduct for " + where);
                    assertEquals(List.of(10000, 10000), recipe.outputChances(), where);
                } else {
                    assertEquals(List.of(10000), recipe.outputChances(), where);
                }
            }
        }
    }

    @Test
    void onlyTheGuardedRowsRejectDustRegistrations() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            boolean guarded = cells[4].equals("1");
            var recipes = run(registration("crop_dust_" + cells[0],
                Set.of(NamespacedId.parse("gt6modern:forms/dust")), cells[1]));
            assertEquals(guarded ? 0 : 2, recipes.size(),
                "dust guard for " + cells[1] + " (L" + cells[0] + ")");
        }
    }
}
