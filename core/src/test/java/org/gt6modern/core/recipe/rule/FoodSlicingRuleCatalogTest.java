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

/** Direct coverage for {@link FoodSlicingRuleCatalog} (zero test references): the Food/Crops
 * slicers, exercised through the potato rows. One `cropPotato`-tagged registration drives the
 * L807/L808 pair out of the sixteen calls; the other rows need their own registrations. */
class FoodSlicingRuleCatalogTest {
    private static RecipeItemStack potatoRegistration() {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:crop_potato_item"), 1,
                Set.of(FoodCropRuleCatalog.tag("cropPotato")), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack registration(String tag, String itemPath) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + itemPath), 1,
                Set.of(FoodCropRuleCatalog.tag(tag)), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<String, UniversalProcessingRecipe> run(String loader) {
        return run(loader, "cropPotato", "crop_potato_item");
    }

    private static Map<String, UniversalProcessingRecipe> run(String loader, String tag, String itemPath) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodSlicingRuleCatalog.append(loader, List.of(registration(tag, itemPath)), recipes, sources);
        Map<String, UniversalProcessingRecipe> byPath = new LinkedHashMap<>();
        for (var entry : recipes.entrySet()) {
            byPath.put(entry.getKey().value().path(), entry.getValue());
        }
        return byPath;
    }

    private static UniversalProcessingRecipe at(Map<String, UniversalProcessingRecipe> byPath, String marker) {
        return byPath.entrySet().stream()
                .filter(entry -> entry.getKey().contains(marker))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing slicer row " + marker));
    }

    @Test
    void loaderFiltersTheRows() {
        assertEquals(0, run("Food").size(), "potato rows belong to the Crops loader");
        assertEquals(2, run("Crops").size(), "potato has a L807 and a L808 slicer call");
    }

    @Test
    void potatoRowsKeepMoldOutputCountAndKinetics() {
        Map<String, UniversalProcessingRecipe> crops = run("Crops");
        UniversalProcessingRecipe l807 = at(crops, "_l807_");
        assertEquals(StarterRecipeMaps.SLICER, l807.recipeMapId());
        assertEquals(16L, l807.durationTicks());
        assertEquals(16L, l807.energy().unitsPerTick());
        assertEquals(2, l807.itemInputs().size(), "crop plus physical nonconsuming mold");
        assertEquals(1, l807.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_9000"),
                l807.itemOutputs().get(0).itemId());
        assertEquals(1L, l807.itemOutputs().get(0).itemCount());
        assertEquals(List.of(10000), l807.outputChances());

        UniversalProcessingRecipe l808 = at(crops, "_l808_");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_8000"),
                l808.itemOutputs().get(0).itemId());
        assertEquals(1L, l808.itemOutputs().get(0).itemCount());
    }

    @Test
    void everyRecipeIdNamesItsLoaderRowAndActualItem() {
        for (String id : run("Crops").keySet()) {
            assertTrue(id.startsWith("slicer/f05_crops_l"), id);
            assertTrue(id.contains("crop_potato"), id);
        }
    }

    /** loader|line|tag|mold meta|output meta|count|excluded tags ('|' separated, may be empty). */
    private static final List<String> ROWS = List.of(
        "Food|130|foodCheese|10901|1001|4|",
        "Food|297|foodBoiledegg|10901|1072|4|listAllmeatsubstitute",
        "Crops|477|cropAppleGreen|10907|211|4|",
        "Crops|481|cropAppleYellow|10907|221|4|",
        "Crops|485|cropAppleDarkRed|10907|241|4|",
        "Crops|489|cropAppleRed|10907|231|4|",
        "Crops|637|cropLemon|10901|1|4|cropCitron|cropBuddhaHand",
        "Crops|779|cropBanana|10901|91|4|",
        "Crops|788|cropAnanas|10901|271|4|",
        "Crops|797|cropCarrot|10901|81|4|",
        "Crops|807|cropPotato|10901|9000|1|",
        "Crops|808|cropPotato|10902|8000|1|",
        "Crops|817|cropTomato|10901|11|4|",
        "Crops|825|cropCucumber|10901|41|4|",
        "Crops|831|cropPickle|10901|43|4|",
        "Crops|837|cropOnion|10901|31|4|"
        );

    /** line|alias tag that must produce the same row. */
    private static final List<String> ALIASES = List.of(
        "779|cropRedBanana",
        "788|cropPineapple",
        "797|cropWildcarrots",
        "831|foodPickles"
        );

    @Test
    void everyRowProducesItsExactSlicerRecipe() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            String loader = cells[0];
            int line = Integer.parseInt(cells[1]);
            String where = cells[2] + " (" + loader + " L" + line + ")";
            var recipes = run(loader, cells[2], "probe_item");
            long sharing = ROWS.stream().filter(spec2 -> spec2.split("\\|", -1)[2].equals(cells[2])
                && spec2.split("\\|", -1)[0].equals(loader)).count();
            assertEquals(sharing, recipes.size(),
                "one recipe per row sharing tag " + cells[2] + " for " + where);
            var recipe = recipes.values().stream()
                .filter(candidate -> candidate.id().value().path().contains("_l" + line + "_"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no slicer recipe for " + where));
            assertTrue(recipe.id().value().path().contains(
                    "f05_" + loader.toLowerCase(java.util.Locale.ROOT) + "_l" + line + "_"),
                "line in id for " + where + ": " + recipe.id().value().path());
            assertEquals(2, recipe.itemInputs().size(), "crop plus physical mold for " + where);
            assertEquals(NamespacedId.parse("gt6modern:probe_item"),
                ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
                    recipe.itemInputs().get(0).selector()).itemId(), "input item for " + where);
            assertEquals(1L, recipe.itemInputs().get(0).itemCount(), "input count for " + where);
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + cells[3]),
                ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
                    recipe.itemInputs().get(1).selector()).itemId(), "mold identity for " + where);
            assertEquals(0L, recipe.itemInputs().get(1).itemCount(),
                "the mold is physical but nonconsuming for " + where);
            assertEquals(1, recipe.itemOutputs().size(), "single output for " + where);
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + cells[4]),
                recipe.itemOutputs().get(0).itemId(), "output identity for " + where);
            assertEquals(Long.parseLong(cells[5]), recipe.itemOutputs().get(0).itemCount(),
                "output count for " + where);
        }
    }

    @Test
    void aliasesProduceTheSameRow() {
        for (String spec : ALIASES) {
            String[] cells = spec.split("\\|", -1);
            var recipes = run("Crops", cells[1], "probe_item");
            assertEquals(1, recipes.size(), "alias " + cells[1] + " must still slice");
            assertTrue(recipes.values().iterator().next().id().value().path()
                    .contains("_l" + cells[0] + "_"),
                "alias " + cells[1] + " must map to line " + cells[0]);
        }
    }

    @Test
    void excludedTagsSuppressOnlyTheirOwnRow() {
        for (String spec : ROWS) {
            String[] cells = spec.split("\\|", -1);
            if (cells[6].isEmpty()) continue;
            for (String excluded : cells[6].split("\\|")) {
                var tags = new java.util.TreeSet<NamespacedId>();
                tags.add(FoodCropRuleCatalog.tag(cells[2]));
                tags.add(FoodCropRuleCatalog.tag(excluded));
                var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:probe_item"), 1,
                    tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
                Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
                FoodSlicingRuleCatalog.append(cells[0], List.of(stack), recipes,
                    new LinkedHashMap<>());
                assertTrue(recipes.values().stream().noneMatch(recipe -> recipe.id().value().path()
                        .contains("_l" + cells[1] + "_")),
                    "excluded tag " + excluded + " must suppress line " + cells[1]);
            }
        }
    }
}
