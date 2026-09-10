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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropExtractionFallbackRuleTest {
    @Test
    void fourCropExtractionPairsKeepFluidsPlantRemainsAndChances() {
        for (var site : List.of(
                new Site("cropFlax", "lubricant", 30, 20, 3000, 4000, false),
                new Site("cropCanola", "lubricant", 70, 60, 3000, 4000, false),
                new Site("cropIvy", "potion_poison", 500, 250, 7000, 8000, false),
                new Site("cropCandle", "juice", 25, 20, 10000, 10000, true))) {
            var input = item("example:" + site.name().toLowerCase(java.util.Locale.ROOT), site.name(), 1);
            var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(input)));
            assertExtraction(index, StarterRecipeMaps.SQUEEZER, input, site, false);
            assertExtraction(index, StarterRecipeMaps.JUICER, input, site, true);
        }
    }

    @Test
    void cropIvyAlsoDistillsAwkwardPotionIntoPoisonWithoutSolidOutput() {
        // Loader_Recipes_Crops.java:338 adds the Distillery route for every cropIvy registration.
        var input = item("example:cropivy", "cropIvy", 1);
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(input)));
        var recipe = index.find(StarterRecipeMaps.DISTILLERY, 0, List.of(input),
            List.of(new FluidVolume(FluidId.gt6Modern("potion_awkward"), 750)),
            StarterEnergyTypes.HEAT, 16).orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_awkward"), 750)),
            recipe.fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_poison"), 750)),
            recipe.fluidOutputs());
        assertEquals(List.of(), recipe.itemOutputs(), "crop distill route has no solid output");
        assertEquals(List.of(), recipe.outputChances());
        assertEquals(48, recipe.durationTicks());
    }

    @Test
    void genericCropFlowerLeafAndSaplingFallbacksKeepExactRemainCountsAndChances() {
        for (var site : List.of(
                new Fallback("crop", 1, 9000, 4500),
                new Fallback("flower", 1, 4000, 2000),
                new Fallback("treeLeaves", 1, 6000, 3000),
                new Fallback("treeSapling", 2, 6000, 3000))) {
            var input = item("example:" + site.name().toLowerCase(java.util.Locale.ROOT), site.name(), 1);
            var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(input)));
            assertFallback(index, StarterRecipeMaps.SHREDDER, StarterEnergyTypes.KINETIC_ROTATION,
                input, site.remains(), site.shredChance());
            assertFallback(index, StarterRecipeMaps.MORTAR, StarterEnergyTypes.KINETIC_PUSH,
                input, site.remains(), site.mortarChance());
        }
    }

    @Test
    void validMaterialDataSuppressesOnlyTheGenericCropAndFlowerFallbacks() {
        for (String name : List.of("crop", "flower")) {
            var material = FoodMaterialItems.resolve(MaterialId.gt6Modern("wheat"), "dust", 1).orElseThrow();
            var tagged = new RecipeItemStack(material.itemId(), material.itemCount(),
                Set.of(FoodCropRuleCatalog.tag(name)), material.components(), material.componentPatch(),
                material.materialForm());
            var expansion = FoodCropRuleCatalog.expandWithSources(List.of(tagged));
            assertTrue(expansion.sources().values().stream().noneMatch(source ->
                Set.of("886", "887", "900", "901").contains(source.legacyLines())));
        }
        var automaticNames = List.of("cropCurryleaf", "cropCinnamon", "cropHazelnut",
            "cropPistachio", "cropAlmond", "cropPeanut", "cropNutmeg", "cropCoffee",
            "cropChilipepper", "cropCocoa", "cropWheat", "cropPotato", "cropRye",
            "cropBarley", "cropOats", "cropAbyssalOats", "cropRice", "cropCorn",
            "cropTea", "cropIndigo", "cropPeppercorn");
        for (String automaticName : automaticNames) {
            var automatic = new RecipeItemStack(
                automaticName.equals("cropWheat") ? NamespacedId.parse("minecraft:wheat")
                    : NamespacedId.parse("example:" + automaticName.toLowerCase(java.util.Locale.ROOT)),
                1, Set.of(FoodCropRuleCatalog.tag("crop"), FoodCropRuleCatalog.tag(automaticName)),
                Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
            var automaticExpansion = FoodCropRuleCatalog.expandWithSources(List.of(automatic));
            assertTrue(automaticExpansion.sources().values().stream().noneMatch(source ->
                Set.of("886", "887").contains(source.legacyLines())), automaticName);
        }

        var material = FoodMaterialItems.resolve(MaterialId.gt6Modern("wheat"), "dust", 1).orElseThrow();
        for (String name : List.of("treeLeaves", "treeSapling")) {
            var tagged = new RecipeItemStack(material.itemId(), material.itemCount(),
                Set.of(FoodCropRuleCatalog.tag(name)), material.components(), material.componentPatch(),
                material.materialForm());
            var expansion = FoodCropRuleCatalog.expandWithSources(List.of(tagged));
            assertTrue(expansion.sources().values().stream().anyMatch(source ->
                Set.of("912", "913", "923", "924").contains(source.legacyLines())));
        }
    }

    private static void assertExtraction(UniversalRecipeIndex index, RecipeMapId map,
            RecipeItemStack input, Site site, boolean juicer) {
        var recipe = index.find(map, 0, List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16)
            .orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern(site.fluid()),
            juicer ? site.juiced() : site.squeezed())), recipe.fluidOutputs());
        assertEquals(List.of(site.wax() ? material("wax_plant", "dust_small", 1) : item(12100, 1)),
            recipe.itemOutputs());
        assertEquals(List.of(juicer ? site.juiceChance() : site.squeezeChance()), recipe.outputChances());
        assertEquals(16, recipe.durationTicks());
    }

    private static void assertFallback(UniversalRecipeIndex index, RecipeMapId map,
            org.gt6modern.core.energy.EnergyTypeId energy, RecipeItemStack input, int remains, int chance) {
        var recipe = index.find(map, 0, List.of(input), List.of(), energy, 16).orElseThrow().recipe();
        assertEquals(List.of(item(12100, remains)), recipe.itemOutputs());
        assertEquals(List.of(chance), recipe.outputChances());
        assertEquals(16, recipe.durationTicks());
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static RecipeItemStack item(String id, String tag, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(FoodCropRuleCatalog.tag(tag)),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeItemStack item(int metadata, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private record Site(String name, String fluid, long squeezed, long juiced,
        int squeezeChance, int juiceChance, boolean wax) {}
    private record Fallback(String name, int remains, int shredChance, int mortarChance) {}
}
