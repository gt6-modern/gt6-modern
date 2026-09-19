// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.recipe.rule.FoodMaterialRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodPostFluidMaterialRuleTest {
    @Test
    void dryingAndCreamSeparationKeepTheirExactSolidOutputs() {
        var index = index();
        assertFluidToItem(index, StarterRecipeMaps.DRYING, "maplesap", 250,
            StarterEnergyTypes.HEAT, 16, 200, "distilled_water", 100,
            material("sugar", "dust", 1));
        assertFluidToItem(index, StarterRecipeMaps.DRYING, "reedwater", 200,
            StarterEnergyTypes.HEAT, 16, 100, "distilled_water", 50,
            material("sugar", "dust", 1));
        assertFluidToItem(index, StarterRecipeMaps.CENTRIFUGE, "grcmilk_cream", 250,
            StarterEnergyTypes.KINETIC_ROTATION, 16, 64, null, 0,
            item("gt6modern:standalone_multi_item_food_32117", 1));
    }

    @Test
    void treatedWoodTemplateKeepsFiveNonconsumingCreamRoutes() {
        var index = index();
        var stick = material("wood_treated", "stick", 1);
        for (var site : List.of(
                new Site("soymilk", 50, "grcmilk_cream", 50, 16, null),
                new Site("milk", 50, "grcmilk_cream", 50, 16, null),
                new Site("grcmilk_milk", 50, "grcmilk_cream", 50, 16, null),
                new Site("coconutmilk", 50, "coconutcream", 50, 16, null),
                new Site("grcmilk_cream", 250, null, 0, 64,
                    item("gt6modern:standalone_multi_item_food_32117", 1)))) {
            var recipe = index.find(StarterRecipeMaps.MIXER, 0, List.of(stick),
                List.of(fluid(site.input(), site.inputAmount())), StarterEnergyTypes.ELECTRICITY, 16)
                .orElseThrow().recipe();
            assertEquals(site.ticks(), recipe.durationTicks());
            assertEquals(0, recipe.itemInputs().getFirst().itemCount());
            assertEquals(site.output() == null ? List.of() : List.of(fluid(site.output(), site.outputAmount())),
                recipe.fluidOutputs());
            assertEquals(site.solid() == null ? List.of() : List.of(site.solid()), recipe.itemOutputs());
        }
    }

    @Test
    void greenSlimeAndThreeMilkCoagulationsKeepExactProducts() {
        var index = index();
        assertFluidToItem(index, StarterRecipeMaps.COAGULATOR, "slime", 250,
            StarterEnergyTypes.ELECTRICITY, 0, 256, null, 0,
            item("minecraft:slime_ball", 1));
        assertFluidToItem(index, StarterRecipeMaps.COAGULATOR, "milk", 1000,
            StarterEnergyTypes.ELECTRICITY, 0, 1024, null, 0,
            item("gt6modern:standalone_multi_item_food_1000", 1));
        assertFluidToItem(index, StarterRecipeMaps.COAGULATOR, "grcmilk_milk", 1000,
            StarterEnergyTypes.ELECTRICITY, 0, 1024, null, 0,
            item("gt6modern:standalone_multi_item_food_1000", 1));
        assertFluidToItem(index, StarterRecipeMaps.COAGULATOR, "soymilk", 250,
            StarterEnergyTypes.ELECTRICITY, 0, 1024, null, 0,
            material("tofu", "dust", 1));
    }

    @Test
    void flourGrainMixingRestoresFourRawAndRottenFoodIngots() {
        var index = index();
        var sourceMembers = List.of("wheat", "barley", "rye", "rice", "oat", "abyssal_oat", "corn", "potato");
        for (String flourMaterial : sourceMembers) {
            var flour = material(flourMaterial, "dust", 1);
            for (String family : List.of("meat_raw", "fish_raw", "meat_rotten", "fish_rotten")) {
                var input = material(family, "dust", 1);
                var recipe = index.find(StarterRecipeMaps.MIXER, 0, List.of(flour, input), List.of(),
                    StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
                assertEquals(16, recipe.durationTicks());
                assertEquals(List.of(material(family, "ingot", 1)), recipe.itemOutputs());
            }
        }
    }

    @Test
    void abyssalDoughAndThreeSaltedButterScalesKeepExactCounts() {
        var index = index();
        var abyssal = index.find(StarterRecipeMaps.MIXER, 0,
            List.of(material("abyssal_oat", "dust", 1)), List.of(fluid("hellderberryjuice", 100)),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(List.of(item("gt6modern:standalone_multi_item_food_32006", 1)), abyssal.itemOutputs());
        var sites = List.of(
            new SolidSite("dust", 1, 9, 9, 144),
            new SolidSite("dust_small", 1, 2, 2, 32),
            new SolidSite("dust_tiny", 1, 1, 1, 16));
        for (var site : sites) {
            var recipe = index.find(StarterRecipeMaps.MIXER, 0,
                List.of(material("salt", site.form(), site.salt()),
                    item("gt6modern:standalone_multi_item_food_32117", site.butter())),
                List.of(), StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(site.ticks(), recipe.durationTicks());
            assertEquals(List.of(item("gt6modern:standalone_multi_item_food_32119", site.output())),
                recipe.itemOutputs());
        }
    }

    @Test
    void fiveChocolateMaterialScalesKeepSourceFractions() {
        var index = index();
        var sites = List.of(
            new ChocolateSite("dust", 1, "dust", 1, "dust", 2),
            new ChocolateSite("gem_chipped", 4, "dust", 1, "dust", 2),
            new ChocolateSite("dust_small", 1, "dust_small", 1, "dust_small", 2),
            new ChocolateSite("gem_chipped", 1, "dust_small", 1, "dust_small", 2),
            new ChocolateSite("dust_tiny", 1, "dust_tiny", 1, "dust_tiny", 2));
        for (var site : sites) {
            var recipe = index.find(StarterRecipeMaps.MIXER, 0,
                List.of(material("sugar", site.sugarForm(), site.sugarCount()),
                    material("cocoa", site.cocoaForm(), site.cocoaCount())),
                List.of(), StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(List.of(material("chocolate", site.outputForm(), site.outputCount())),
                recipe.itemOutputs());
        }
    }

    private static UniversalRecipeIndex index() {
        return new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
    }

    private static void assertFluidToItem(UniversalRecipeIndex index, RecipeMapId map,
            String input, long inputAmount, org.gt6modern.core.energy.EnergyTypeId energy,
            long energyRate, long ticks, String output, long outputAmount, RecipeItemStack solid) {
        var recipe = index.find(map, 0, List.of(), List.of(fluid(input, inputAmount)),
            energy, energyRate).orElseThrow().recipe();
        assertEquals(ticks, recipe.durationTicks());
        assertEquals(output == null ? List.of() : List.of(fluid(output, outputAmount)), recipe.fluidOutputs());
        assertEquals(List.of(solid), recipe.itemOutputs());
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, java.util.Set.of(), java.util.Map.of(),
            RecipeComponentPatch.EMPTY, java.util.Optional.empty());
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.gt6Modern(id), amount);
    }
    private record Site(String input, long inputAmount, String output, long outputAmount,
        long ticks, RecipeItemStack solid) {}
    private record SolidSite(String form, long salt, long butter, long output, long ticks) {}
    private record ChocolateSite(String sugarForm, long sugarCount, String cocoaForm,
        long cocoaCount, String outputForm, long outputCount) {}
}
