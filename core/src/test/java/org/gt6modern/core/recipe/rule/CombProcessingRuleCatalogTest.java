// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Locks the legacy MultiItemFood.java:251-270 comb centrifuge mapping. */
class CombProcessingRuleCatalogTest {
    @Test
    void allTwentyCombItemsHaveExactlyOneCentrifugeRecipe() {
        var recipes = CombProcessingRuleCatalog.all();
        assertEquals(20, recipes.size());
        assertEquals(BumbleComb.ALL.size(), recipes.size());
        assertEquals(20, recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        assertEquals(20, CombProcessingRuleCatalog.sources().size());
        for (BumbleComb comb : BumbleComb.ALL) {
            RecipeId id = RecipeId.gt6Modern("centrifuge/f05_comb_" + comb.id());
            var recipe = recipe(comb.id());
            assertEquals(id, recipe.id());
            assertEquals(StarterRecipeMaps.CENTRIFUGE, recipe.recipeMapId());
            assertEquals(64, recipe.durationTicks());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16), recipe.energy());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags());
            assertEquals(0, recipe.selector());
            assertEquals(List.of(), recipe.fluidInputs());
            assertEquals(List.of(new RecipeIngredient(new RecipeItemSelector.Item(
                NamespacedId.parse("gt6modern:comb_" + comb.id()), Map.of()), 1)), recipe.itemInputs());
            assertEquals(recipe.itemOutputs().size(), recipe.outputChances().size());
            assertTrue(!recipe.fluidOutputs().isEmpty(), comb.id());
            var source = CombProcessingRuleCatalog.sources().get(id);
            assertNotNull(source, comb.id());
            assertEquals("RM.Centrifuge.addRecipe1", source.legacySymbol());
            assertEquals("legacy-reference/src/main/java/gregtech/items/MultiItemFood.java",
                source.legacyFile());
            assertEquals(FoodRecipeSource.PINNED_COMMIT, source.legacyCommit());
        }
    }

    @Test
    void twentyCombRowsKeepTheExactLegacyOutputsAmountsAndChances() {
        assertRow("honey", List.of(fluid("for_honey", 100)),
            List.of(material("wax_bee", "dust", 1)), List.of(10000));
        assertRow("water", List.of(fluid("minecraft:water", 1000)),
            List.of(material("wax_bee", "dust", 1)), List.of(10000));
        assertRow("magic", List.of(fluid("potion_ambrosia", 100)),
            List.of(material("wax_magic", "dust", 1)), List.of(10000));
        assertRow("nether", List.of(fluid("blaze", 144)),
            List.of(material("wax_refractory", "dust", 1)), List.of(10000));
        assertRow("end", List.of(fluid("dragonbreath", 125)),
            List.of(material("endstone", "dust", 1)), List.of(10000));
        assertRow("rock", List.of(fluid("concrete", 144)),
            List.of(material("stone", "dust", 1)), List.of(10000));
        assertRow("jungle", List.of(fluid("molten_chocolate", 144)),
            List.of(material("cocoa", "dust", 1), item("minecraft:string", 1)),
            List.of(10000, 1000));
        assertRow("frozen", List.of(fluid("ice", 1000)),
            List.of(material("ice", "dust", 1)), List.of(10000));
        assertRow("shroom", List.of(fluid("mushroomsoup", 1000)),
            List.of(item("minecraft:red_mushroom_block", 1), item("minecraft:brown_mushroom_block", 1)),
            List.of(6000, 6000));
        assertRow("sandy", List.of(fluid("cactuswater", 100)),
            List.of(item("minecraft:sand", 1)), List.of(10000));
        assertRow("clay", List.of(fluid("concrete", 144)),
            List.of(material("clay", "dust", 1), material("clay_brown", "dust", 1),
                material("clay_red", "dust", 1), material("bentonite", "dust", 1),
                material("palygorskite", "dust", 1), material("kaolinite", "dust", 1)),
            List.of(2000, 2000, 2000, 2000, 2000, 2000));
        assertRow("sticky", List.of(fluid("latex", 144)),
            List.of(material("wax_bee", "dust", 1),
                item("gt6modern:standalone_multi_item_food_12050", 1)),
            List.of(10000, 3000));
        assertRow("royal", List.of(fluid("for_honey", 50), fluid("royaljelly", 10)),
            List.of(material("wax_bee", "dust", 1)), List.of(10000));
        assertRow("soul", List.of(fluid("soulsandoil", 50)),
            List.of(material("wax_soulful", "dust", 1), material("soulsand", "dust", 1)),
            List.of(10000, 9000));
        assertRow("amnesic", List.of(fluid("lubricant", 1000)),
            List.of(material("wax_amnesic", "dust", 1)), List.of(10000));
        assertRow("military", List.of(fluid("potion_damage", 50)),
            List.of(material("bone", "dust_small", 4), item("minecraft:bone", 1),
                item("minecraft:rotten_flesh", 1), item("minecraft:spider_eye", 1)),
            List.of(10000, 500, 500, 250));
        assertRow("pyro", List.of(fluid("blaze", 72)),
            List.of(material("blaze", "dust_div72", 8)), List.of(10000));
        assertRow("cryo", List.of(fluid("ice", 500)),
            List.of(material("blizz", "dust_tiny", 1), material("blizz", "stick", 1)),
            List.of(10000, 1000));
        assertRow("aero", List.of(fluid("dragonbreath", 50)),
            List.of(material("blitz", "dust_tiny", 1), material("blitz", "stick", 1),
                material("breeze", "stick", 1)),
            List.of(10000, 500, 500));
        assertRow("tera", List.of(fluid("concrete", 144)),
            List.of(material("basalz", "dust_tiny", 1), material("basalz", "stick", 1)),
            List.of(10000, 1000));
    }

    @Test
    void combRecipesAreWiredIntoTheFoodDomainIndexAndMatchByCombItem() {
        long wired = FoodMaterialRuleCatalog.all().stream()
            .filter(recipe -> recipe.id().value().path().startsWith("centrifuge/f05_comb_")).count();
        assertEquals(20, wired);
        assertTrue(FoodMaterialRuleCatalog.sources().keySet().containsAll(CombProcessingRuleCatalog.sources().keySet()));
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        for (BumbleComb comb : BumbleComb.ALL) {
            var match = index.find(StarterRecipeMaps.CENTRIFUGE, 0, List.of(comb(comb.id())), List.of(),
                StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
            assertEquals(RecipeId.gt6Modern("centrifuge/f05_comb_" + comb.id()), match.recipe().id());
        }
    }

    private static void assertRow(String comb, List<FluidVolume> fluids,
            List<RecipeItemStack> outputs, List<Integer> chances) {
        var recipe = recipe(comb);
        assertEquals(fluids, recipe.fluidOutputs(), comb + " fluid outputs");
        assertEquals(outputs, recipe.itemOutputs(), comb + " item outputs");
        assertEquals(chances, recipe.outputChances(), comb + " chances");
    }

    private static UniversalProcessingRecipe recipe(String comb) {
        RecipeId id = RecipeId.gt6Modern("centrifuge/f05_comb_" + comb);
        return CombProcessingRuleCatalog.all().stream().filter(recipe -> recipe.id().equals(id))
            .findFirst().orElseThrow();
    }

    private static RecipeItemStack comb(String id) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:comb_" + id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static FluidVolume fluid(String id, long mb) {
        return new FluidVolume(FluidId.parse(id.contains(":") ? id : "gt6modern:" + id), mb);
    }
}
