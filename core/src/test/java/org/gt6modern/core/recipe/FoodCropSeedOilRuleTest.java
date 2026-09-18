// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropSeedOilRuleTest {
    @Test
    void sevenSeedGroupsKeepTheirTwoExactExtractionYields() {
        for (var site : List.of(
                new Site("seedSoybean", "seed_oil", 20, 20),
                new Site("seedMelon", "seed_oil", 30, 30),
                new Site("seedRice", "seed_oil", 40, 40),
                new Site("seedWheat", "seed_oil", 50, 50),
                new Site("seedPumpkin", "seed_oil", 60, 60),
                new Site("seedCotton", "lubricant", 5, 5),
                new Site("seedFlax", "lubricant", 10, 10))) {
            var input = item("example:" + site.name().toLowerCase(java.util.Locale.ROOT), site.name());
            var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(input)));
            assertExtraction(index, StarterRecipeMaps.SQUEEZER, input, site.fluid(), site.squeezer());
            assertExtraction(index, StarterRecipeMaps.JUICER, input, site.fluid(), site.juicer());
        }
    }

    @Test
    void canolaFallbackAndSunflowerKeepExactFluidAndPlantRemainBranches() {
        var canola = item("example:seed_canola", "seedCanola");
        var canolaIndex = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(canola)));
        assertExtraction(canolaIndex, StarterRecipeMaps.SQUEEZER, canola, "lubricant", 7,
            item("gt6modern:standalone_multi_item_food_12100"), 3000);
        assertExtraction(canolaIndex, StarterRecipeMaps.JUICER, canola, "lubricant", 6,
            item("gt6modern:standalone_multi_item_food_12100"), 4000);

        var sunflower = item("example:seed_sunflower", "seedSunflower");
        var sunflowerIndex = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(sunflower)));
        assertExtraction(sunflowerIndex, StarterRecipeMaps.SQUEEZER, sunflower, "sunflower_oil", 100);
        assertExtraction(sunflowerIndex, StarterRecipeMaps.JUICER, sunflower, "sunflower_oil", 75);
    }

    @Test
    void dustFormRegistrationsRemainExcludedFromEverySeedExtractionGroup() {
        for (String name : List.of("seedSoybean", "seedMelon", "seedRice", "seedWheat",
                "seedPumpkin", "seedCotton", "seedFlax", "seedCanola", "seedSunflower")) {
            var dust = new RecipeItemStack(NamespacedId.parse("example:dust_" + name.toLowerCase(java.util.Locale.ROOT)),
                1, Set.of(FoodCropRuleCatalog.tag(name), NamespacedId.parse("gt6modern:forms/dust")),
                Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
            var expansion = FoodCropRuleCatalog.expandWithSources(List.of(dust));
            assertTrue(expansion.sources().values().stream().noneMatch(source ->
                Set.of("258", "259", "263", "264", "268", "269", "273", "274", "278", "279",
                    "283", "284", "288", "289", "297", "298", "303", "304")
                    .contains(source.legacyLines())));
        }
    }

    private static void assertExtraction(UniversalRecipeIndex index, RecipeMapId map,
            RecipeItemStack input, String fluid, long amount) {
        assertExtraction(index, map, input, fluid, amount, null, 0);
    }

    private static void assertExtraction(UniversalRecipeIndex index, RecipeMapId map,
            RecipeItemStack input, String fluid, long amount, RecipeItemStack solid, int chance) {
        var recipe = index.find(map, 0, List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16)
            .orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern(fluid), amount)), recipe.fluidOutputs());
        assertEquals(solid == null ? List.of() : List.of(solid), recipe.itemOutputs());
        assertEquals(solid == null ? List.of() : List.of(chance), recipe.outputChances());
        assertEquals(16, recipe.durationTicks());
    }

    private static RecipeItemStack item(String id, String name) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(FoodCropRuleCatalog.tag(name)),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack item(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Site(String name, String fluid, long squeezer, long juicer) {}
}
