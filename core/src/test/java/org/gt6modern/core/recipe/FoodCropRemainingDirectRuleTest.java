// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Remaining direct Loader_Recipes_Crops calls; helper/native calls have separate coverage. */
class FoodCropRemainingDirectRuleTest {
    @Test
    void desertNovaBambooAndGrassDryingKeepCleanInstallOutputs() {
        var expansion = expand(item("example:nova", 1, "flowerDesertNova"),
            item("example:bamboo", 1, "bamboo"), item("example:bale", 1, "baleGrass"),
            item("example:grass", 1, "itemGrass"));
        assertRecipe(expansion, 57, StarterRecipeMaps.SQUEEZER,
            List.of(item("minecraft:green_dye", 2)), List.of(fluid("cactuswater", 100)), 16);
        assertRecipe(expansion, 58, StarterRecipeMaps.JUICER,
            List.of(item("minecraft:green_dye", 2)), List.of(fluid("cactuswater", 75)), 16);
        assertRecipe(expansion, 76, StarterRecipeMaps.COKE_OVEN,
            List.of(material("charcoal", "stick", 1)), List.of(fluid("creosote", 50)), 1800);
        assertRecipe(expansion, 121, StarterRecipeMaps.DRYING,
            List.of(baleDry()), List.of(fluid("distilled_water", 180)), 360);
        assertRecipe(expansion, 138, StarterRecipeMaps.DRYING,
            List.of(item("gt6modern:standalone_multi_item_food_12001", 1)),
            List.of(fluid("distilled_water", 20)), 40);
    }

    @Test
    void hempAndFlaxLoomRoutesKeepSelectorValuesCountsAndVanillaOutputs() {
        var expansion = expand(item("example:hemp", 9, "cropHemp"), item("example:flax", 4, "cropFlax"));
        assertLoom(expansion, 310, 10, 4, "gt6modern:machine/placeable/32011");
        assertLoom(expansion, 311, 0, 9, "minecraft:white_wool");
        assertLoom(expansion, 312, 1, 3, "minecraft:string");
        assertLoom(expansion, 316, 0, 4, "minecraft:white_wool");
        assertLoom(expansion, 317, 1, 2, "minecraft:string");
    }

    @Test
    void hopsCornAndDevilishMaizeKeepEveryReviewedWaterRoute() {
        var expansion = expand(item("example:hops", 1, "cropHops"),
            item("example:corn", 1, "cropCorn"), item("example:maize", 1, "cropDevilishMaize"));
        for (int line : List.of(377, 456, 463)) {
            var recipes = recipesAt(expansion, line);
            assertEquals(4, recipes.size(), "Crops" + line);
            assertEquals(Set.of("minecraft:water", "gt6modern:potion_mineralwater",
                    "gt6modern:distilled_water", "gt6modern:spectral_dew"),
                recipes.stream().map(recipe -> recipe.fluidInputs().getFirst().fluidId().toString())
                    .collect(java.util.stream.Collectors.toSet()));
            String output = line == 377 ? "mash_hops" : "mash_corn";
            assertTrue(recipes.stream().allMatch(recipe ->
                recipe.fluidInputs().getFirst().amountMb() == 250
                    && recipe.fluidOutputs().equals(List.of(fluid(output, 250)))));
        }
    }

    @Test
    void optionalDriedLeavesUseTheFirstRegisteredOutputIdentity() {
        var registrations = new ArrayList<RecipeItemStack>();
        for (var pair : List.of(
                new Pair("cropTobacco", "leafTobaccoDried", 381),
                new Pair("cropCoca", "leafCocaDried", 385),
                new Pair("budCannabis", "budCannabisDried", 389),
                new Pair("leafCannabis", "leafCannabisDried", 393))) {
            registrations.add(item("example:" + pair.raw().toLowerCase(java.util.Locale.ROOT), 1, pair.raw()));
            registrations.add(item("example:" + pair.dried().toLowerCase(java.util.Locale.ROOT), 1, pair.dried()));
        }
        var expansion = FoodCropRuleCatalog.expandWithSources(registrations);
        for (var pair : List.of(
                new Pair("cropTobacco", "leafTobaccoDried", 381),
                new Pair("cropCoca", "leafCocaDried", 385),
                new Pair("budCannabis", "budCannabisDried", 389),
                new Pair("leafCannabis", "leafCannabisDried", 393))) {
            assertRecipe(expansion, pair.line(), StarterRecipeMaps.DRYING,
                List.of(item("example:" + pair.dried().toLowerCase(java.util.Locale.ROOT), 1)),
                List.of(fluid("distilled_water", 25)), 50);
        }
    }

    @Test
    void appleBathUsesEightCanonicalGoldMaterialUnits() {
        var expansion = expand(item("example:apple", 1, "cropApple"));
        assertRecipe(expansion, 493, StarterRecipeMaps.BATH, List.of(item("minecraft:golden_apple", 1)),
            List.of(), 128);
        assertEquals(List.of(fluid("molten_gold", 8000)), recipeAt(expansion, 493).fluidInputs());
    }

    @Test
    void pomegranateAndFourGrapesKeepDryingOutputs() {
        var expansion = expand(item("example:pomegranate", 1, "cropPomegranate"),
            item("example:red", 1, "cropGrapeRed"), item("example:purple", 1, "cropGrapePurple"),
            item("example:white", 1, "cropGrapeWhite"), item("example:green", 1, "cropGrapeGreen"));
        for (var site : List.of(new Dry(716, 101), new Dry(746, 67), new Dry(751, 71),
                new Dry(756, 64), new Dry(761, 61))) {
            assertRecipe(expansion, site.line(), StarterRecipeMaps.DRYING,
                List.of(item("gt6modern:standalone_multi_item_food_" + site.output(), 1)),
                List.of(fluid("distilled_water", 50)), 100);
        }
    }

    @Test
    void carrotPotatoTomatoCucumberAndSpiceleafKeepPackingAndBathFamilies() {
        var tomato = item("example:tomato", 1, "cropTomato");
        var expansion = expand(item("example:carrot", 1, "cropCarrot"),
            item("example:potato", 1, "cropPotato"), tomato,
            item("example:cucumber", 1, "cropCucumber"), item("example:spice", 1, "cropSpiceleaf"));
        assertPacking(expansion, 798, 31000, 31004);
        assertPacking(expansion, 866, 31000, 31003);
        var potato = recipesAt(expansion, 810);
        assertFalse(potato.isEmpty());
        assertTrue(potato.stream().allMatch(recipe -> recipe.itemOutputs().equals(
            List.of(item("gt6modern:standalone_multi_item_food_32700", 1)))));
        assertRecipe(expansion, 819, StarterRecipeMaps.BATH,
            List.of(item("gt6modern:standalone_multi_item_food_20", 1)), List.of(), 16);
        assertEquals(List.of(fluid("rainbowsap", 100)), recipeAt(expansion, 819).fluidInputs());
        var pickles = recipesAt(expansion, 827);
        assertEquals(Set.of("vinegar", "applevinegar", "canevinegar", "ricevinegar"),
            pickles.stream().map(recipe -> recipe.fluidInputs().getFirst().fluidId().value().path())
                .collect(java.util.stream.Collectors.toSet()));
        assertTrue(pickles.stream().allMatch(recipe -> recipe.fluidInputs().getFirst().amountMb() == 50
            && recipe.itemOutputs().equals(List.of(item("gt6modern:standalone_multi_item_food_42", 1)))));
    }

    private static FoodCropRuleCatalog.Expansion expand(RecipeItemStack... registrations) {
        return FoodCropRuleCatalog.expandWithSources(List.of(registrations));
    }
    private static UniversalProcessingRecipe recipeAt(FoodCropRuleCatalog.Expansion expansion, int line) {
        return recipesAt(expansion, line).getFirst();
    }
    private static List<UniversalProcessingRecipe> recipesAt(FoodCropRuleCatalog.Expansion expansion, int line) {
        return expansion.recipes().stream().filter(recipe ->
            Integer.toString(line).equals(expansion.sources().get(recipe.id()).legacyLines()))
            .sorted(Comparator.comparing(recipe -> recipe.id().toString())).toList();
    }
    private static void assertRecipe(FoodCropRuleCatalog.Expansion expansion, int line, RecipeMapId map,
            List<RecipeItemStack> outputs, List<FluidVolume> fluids, long ticks) {
        var recipe = recipeAt(expansion, line);
        assertEquals(map, recipe.recipeMapId(), "Crops" + line);
        assertEquals(outputs, recipe.itemOutputs(), "Crops" + line);
        assertEquals(fluids, recipe.fluidOutputs(), "Crops" + line);
        assertEquals(ticks, recipe.durationTicks(), "Crops" + line);
    }
    private static void assertLoom(FoodCropRuleCatalog.Expansion expansion, int line, int selector,
            long sourceCount, String output) {
        var recipe = recipeAt(expansion, line);
        assertEquals(StarterRecipeMaps.LOOM, recipe.recipeMapId());
        assertEquals(selector, recipe.selector());
        assertEquals(sourceCount, recipe.itemInputs().stream().mapToLong(RecipeIngredient::itemCount).max().orElseThrow());
        assertEquals(List.of(item(output, 1)), recipe.itemOutputs());
    }
    private static void assertPacking(FoodCropRuleCatalog.Expansion expansion, int line, int container, int output) {
        var recipe = recipeAt(expansion, line);
        assertEquals(StarterRecipeMaps.BOXINATOR, recipe.recipeMapId());
        assertEquals(List.of(item("gt6modern:standalone_multi_item_food_" + output, 1)), recipe.itemOutputs());
        assertTrue(recipe.itemInputs().stream().anyMatch(input -> input.selector().equals(
            FoodMaterialItems.selector(item("gt6modern:standalone_multi_item_food_" + container, 1)))));
    }
    private static RecipeItemStack baleDry() {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:bale_grass"), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static RecipeItemStack item(String id, long count, String... tags) {
        return new RecipeItemStack(NamespacedId.parse(id), count,
            java.util.Arrays.stream(tags).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id.contains(":") ? id : "gt6modern:" + id), amount);
    }
    private record Pair(String raw, String dried, int line) {}
    private record Dry(int line, int output) {}
}
