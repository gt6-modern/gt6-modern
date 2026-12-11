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
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropSeedRuleCatalog} (zero test references): the Crops L258-304
 * seed Squeezer/Juicer listeners, driven through the real registration path. */
class FoodCropSeedRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, String legacyName, NamespacedId... extraTags) {
        var tags = new java.util.TreeSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(legacyName));
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropSeedRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes,
            org.gt6modern.core.recipe.RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map))
                .findFirst().orElseThrow(() -> new AssertionError("missing " + map));
    }

    @Test
    void riceSeedProducesSqueezerAndJuicerWithSeedOil() {
        var recipes = run(registration("seed_rice_item", "seedRice"));
        assertEquals(2, recipes.size());
        for (var recipe : recipes.values()) {
            assertEquals(1, recipe.itemInputs().size());
            assertTrue(recipe.itemOutputs().isEmpty(), "no remains on the plain rice row");
            assertTrue(recipe.outputChances().isEmpty());
            assertEquals(1, recipe.fluidOutputs().size());
            assertEquals(FluidId.gt6Modern("seed_oil"), recipe.fluidOutputs().get(0).fluidId());
            assertEquals(40L, recipe.fluidOutputs().get(0).amountMb());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
        }
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l268_")));
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l269_")));
    }

    @Test
    void canolaSeedCarriesRemainsAndPerMachineChances() {
        var recipes = run(registration("seed_canola_item", "seedCanola"));
        assertEquals(2, recipes.size());
        var squeezer = onMap(recipes, StarterRecipeMaps.SQUEEZER);
        var juicer = onMap(recipes, StarterRecipeMaps.JUICER);
        assertEquals(List.of(3000), squeezer.outputChances());
        assertEquals(List.of(4000), juicer.outputChances());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                squeezer.itemOutputs().get(0).itemId());
        assertEquals(1L, squeezer.itemOutputs().get(0).itemCount());
        assertEquals(FluidId.gt6Modern("lubricant"), squeezer.fluidOutputs().get(0).fluidId());
        assertEquals(7L, squeezer.fluidOutputs().get(0).amountMb());
        assertEquals(6L, juicer.fluidOutputs().get(0).amountMb());
    }

    @Test
    void dustTaggedSeedIsSkipped() {
        var recipes = run(registration("seed_rice_dust", "seedRice", NamespacedId.parse("gt6modern:forms/dust")));
        assertEquals(0, recipes.size());
    }

    /** names (comma) | squeezer line | juicer line | fluid | squeezed | juiced | remains meta
     * (0 = none) | squeeze chance | juice chance. */
    private static final List<String> GROUPS = List.of(
        "seedSoybean,seedCoffee,seedCrop,seedThistle,seedFlower,seedWitherShrub,seedHellderberry,seedGhost,seedQuartzBerry,seedHellBush|258|259|seed_oil|20|20|0|0|0",
        "seedMelon,seedStrawberry,seedTurnip,seedBeet,seedCorn,seedsAcresia,seedMisc|263|264|seed_oil|30|30|0|0|0",
        "seedRice,seedApple,seedGrape,seedTea,seedCabbage,seedPurplePear|268|269|seed_oil|40|40|0|0|0",
        "seedWheat,seedBarley,seedOats,seedAbyssalOats,seedRye,seedCamellia|273|274|seed_oil|50|50|0|0|0",
        "seedPumpkin,seedDarkFruit,seedAspectrus|278|279|seed_oil|60|60|0|0|0",
        "seedCotton,seedHemp|283|284|lubricant|5|5|0|0|0",
        "seedFlax|288|289|lubricant|10|10|0|0|0",
        "seedCanola|297|298|lubricant|7|6|12100|3000|4000",
        "seedSunflower|303|304|sunflower_oil|100|75|0|0|0"
        );

    @Test
    void everyDeclaredSeedNameProducesItsExactSqueezerAndJuicerPair() {
        for (String spec : GROUPS) {
            String[] cells = spec.split("\\|", -1);
            for (String name : cells[0].split(",")) {
                var recipes = run(registration("seed_item_" + name.toLowerCase(java.util.Locale.ROOT), name));
                assertEquals(2, recipes.size(), "squeezer plus juicer for " + name);
                var squeezer = onMap(recipes, StarterRecipeMaps.SQUEEZER);
                var juicer = onMap(recipes, StarterRecipeMaps.JUICER);
                assertTrue(squeezer.id().value().path().contains("_l" + cells[1] + "_"),
                    "squeezer line for " + name + ": " + squeezer.id().value().path());
                assertTrue(juicer.id().value().path().contains("_l" + cells[2] + "_"),
                    "juicer line for " + name + ": " + juicer.id().value().path());
                assertEquals(FluidId.gt6Modern(cells[3]),
                    squeezer.fluidOutputs().get(0).fluidId(), "squeezer fluid for " + name);
                assertEquals(FluidId.gt6Modern(cells[3]),
                    juicer.fluidOutputs().get(0).fluidId(), "juicer fluid for " + name);
                assertEquals(Long.parseLong(cells[4]), squeezer.fluidOutputs().get(0).amountMb(),
                    "squeezed mb for " + name);
                assertEquals(Long.parseLong(cells[5]), juicer.fluidOutputs().get(0).amountMb(),
                    "juiced mb for " + name);
                assertEquals(16L, squeezer.durationTicks(), "squeezer duration for " + name);
                assertEquals(16L, juicer.durationTicks(), "juicer duration for " + name);
                assertEquals(16L, squeezer.energy().unitsPerTick(), "squeezer energy for " + name);
                assertEquals(16L, juicer.energy().unitsPerTick(), "juicer energy for " + name);
                int remains = Integer.parseInt(cells[6]);
                if (remains == 0) {
                    assertTrue(squeezer.itemOutputs().isEmpty(), "no remains for " + name);
                    assertTrue(squeezer.outputChances().isEmpty(), "no chances for " + name);
                } else {
                    assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + remains),
                        squeezer.itemOutputs().get(0).itemId(), "remains for " + name);
                    assertEquals(List.of(Integer.parseInt(cells[7])), squeezer.outputChances(),
                        "squeeze chance for " + name);
                    assertEquals(List.of(Integer.parseInt(cells[8])), juicer.outputChances(),
                        "juice chance for " + name);
                }
            }
        }
    }
}
