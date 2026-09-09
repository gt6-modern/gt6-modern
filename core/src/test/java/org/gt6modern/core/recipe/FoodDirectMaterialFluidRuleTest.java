// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.recipe.rule.FoodDirectMaterialFluidRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialRuleCatalog;
import org.junit.jupiter.api.Test;

class FoodDirectMaterialFluidRuleTest {
    private static final List<String> WATERS = List.of("minecraft:water",
        "gt6modern:potion_mineralwater", "gt6modern:distilled_water", "gt6modern:spectral_dew");

    @Test
    void sourceSidecarsKeepTheFixedLoaderColumnAndOperation() {
        assertTrue(FoodDirectMaterialFluidRuleCatalog.sources().values().stream().allMatch(source ->
            source.sourceEntryKey().contains("-c23-addrecipe1-")));
    }

    @Test
    void milkDustAndSevenSelectorZeroSweetenerDistillationsKeepExactAmounts() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        assertUniversal(index, StarterRecipeMaps.MIXER, material("milk", "dust", 1),
            "soda", 500, "spoiledmilk", 1000, 16, 16);
        for (var site : List.of(
                new Site(559, "royaljelly", 10, "distilled_water", 1, "sugar", "dust", 1, 16, 16),
                new Site(560, "for_honey", 100, "distilled_water", 10, "sugar", "dust_small", 2, 16, 16),
                new Site(561, "grc_honey", 100, "distilled_water", 10, "sugar", "dust_small", 2, 16, 16),
                new Site(562, "honey", 100, "distilled_water", 10, "sugar", "dust_small", 2, 16, 16),
                new Site(563, "honeydew", 100, "distilled_water", 10, "sugar", "dust", 1, 16, 16),
                new Site(564, "reedwater", 100, "distilled_water", 50, "sugar", "dust", 1, 80, 16),
                new Site(565, "beetjuice", 100, "distilled_water", 50, "sugar", "dust", 1, 80, 16))) {
            var recipe = index.find(StarterRecipeMaps.DISTILLERY, 0, List.of(),
                List.of(fluid(site.inputFluid(), site.inputAmount())), StarterEnergyTypes.HEAT,
                site.energy()).orElseThrow().recipe();
            assertEquals(site.ticks(), recipe.durationTicks(), "Food" + site.line());
            assertEquals(List.of(fluid(site.outputFluid(), site.outputAmount())), recipe.fluidOutputs());
            assertEquals(List.of(material(site.material(), site.form(), site.count())), recipe.itemOutputs());
            assertTrue(index.find(StarterRecipeMaps.DISTILLERY, 1, List.of(),
                List.of(fluid(site.inputFluid(), site.inputAmount())), StarterEnergyTypes.HEAT,
                site.energy()).isEmpty());
        }
    }

    @Test
    void sauceAndGrenadeDistillationsKeepTheirMaterialsRatesAndFluids() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        for (var site : List.of(
                new FluidSite("chili", "dust", 1, "potion_hotsauce", 750,
                    "potion_diabolosauce", 750, 128, 16),
                new FluidSite("chili", "dust", 1, "potion_diabolosauce", 750,
                    "potion_diablosauce", 750, 128, 64),
                new FluidSite("gunpowder", "dust", 1, "potion_diablosauce", 250,
                    "potion_diablosauce_strong", 250, 128, 64),
                new FluidSite("gunpowder", "dust", 1, "potion_lemonade", 250,
                    "potion_cavejohnsonsgrenadejuice", 250, 128, 64))) {
            assertUniversal(index, StarterRecipeMaps.DISTILLERY,
                material(site.material(), site.form(), site.count()), site.inputFluid(), site.inputAmount(),
                site.outputFluid(), site.outputAmount(), site.ticks(), site.energy());
        }
    }

    @Test
    void fourWaterFamilyKeepsCoffeeDoughMilkTeaMineralAndHolyWaterBranches() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        for (String water : WATERS) {
            assertUniversal(index, StarterRecipeMaps.DISTILLERY, material("coffee", "dust", 1),
                water, 750, "potion_darkcoffee", 750, 48, 16);
            assertUniversal(index, StarterRecipeMaps.DISTILLERY, material("coffee", "dust_tiny", 3),
                water, 250, "potion_darkcoffee", 250, 16, 16);
            var dough = index.find(StarterRecipeMaps.MIXER, 0,
                List.of(material("wheat", "dust", 1)), List.of(fluid(water, 250)),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals("gt6modern:standalone_multi_item_food_32000",
                dough.itemOutputs().getFirst().itemId().toString());
            assertEquals(2, dough.itemOutputs().getFirst().itemCount());
            assertUniversal(index, StarterRecipeMaps.MIXER, material("milk", "dust", 1),
                water, 500, "milk", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.MIXER, material("honey", "dust", 1),
                water, 500, "for_honey", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.MIXER, material("honeydew", "dust", 1),
                water, 500, "honeydew", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.MIXER, material("tea", "dust_tiny", 1),
                water, 750, "tea", 750, 16, 16);
            assertUniversal(index, StarterRecipeMaps.MIXER, material("tea", "dust_small", 1),
                water, 1687, "tea", 1687, 36, 16);
            assertUniversal(index, StarterRecipeMaps.MIXER, material("tea", "dust", 1),
                water, 6750, "tea", 6750, 144, 16);
            assertUniversal(index, StarterRecipeMaps.INJECTOR, material("magnesium", "dust", 1),
                water, 1000, "potion_mineralwater", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.INJECTOR, material("calcium", "dust", 1),
                water, 1000, "potion_mineralwater", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.INJECTOR, material("ambrosium", "dust_tiny", 1),
                water, 1000, "holy_water", 1000, 16, 16);
            assertUniversal(index, StarterRecipeMaps.INJECTOR, material("holystone", "dust", 1),
                water, 1000, "holy_water", 1000, 16, 16);
        }
    }

    @Test
    void mapleSapSelectorZeroDistillationKeepsBothFluidOutputs() {
        var recipe = new FluidRecipeIndex(StarterFluidProcessingRecipes.all()).find(
            StarterRecipeMaps.DISTILLERY, 0, List.of(fluid("maplesap", 125)),
            StarterEnergyTypes.HEAT, 16).orElseThrow();
        assertEquals(80, recipe.durationTicks());
        assertEquals(List.of(fluid("maplesyrup", 50), fluid("distilled_water", 50)), recipe.fluidOutputs());
    }

    private static void assertUniversal(UniversalRecipeIndex index, RecipeMapId map, RecipeItemStack item,
            String inputFluid, long inputAmount, String outputFluid, long outputAmount,
            long ticks, long energy) {
        var type = map.equals(StarterRecipeMaps.DISTILLERY) ? StarterEnergyTypes.HEAT
            : StarterEnergyTypes.ELECTRICITY;
        var recipe = index.find(map, 0, List.of(item), List.of(fluid(inputFluid, inputAmount)),
            type, energy).orElseThrow().recipe();
        assertEquals(ticks, recipe.durationTicks());
        assertEquals(List.of(fluid(outputFluid, outputAmount)), recipe.fluidOutputs());
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id.contains(":") ? id : "gt6modern:" + id), amount);
    }
    private record Site(int line, String inputFluid, long inputAmount, String outputFluid,
        long outputAmount, String material, String form, long count, long ticks, long energy) {}
    private record FluidSite(String material, String form, long count, String inputFluid,
        long inputAmount, String outputFluid, long outputAmount, long ticks, long energy) {}
}
