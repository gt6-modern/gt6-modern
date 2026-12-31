// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodOrganicReplicationRuleCatalogTest {
    private static final NamespacedId SELECTOR_TAG = NamespacedId.parse("gt6modern:selector_tag");
    private static final NamespacedId SELECTOR_COMPONENT = NamespacedId.parse("gt6modern:selector_configuration");

    @Test
    void sixtyCropRowsProduceFourLegacyVariantsWithCatalystsAndBiomassFluids() {
        var recipes = FoodOrganicReplicationRuleCatalog.all();
        var rows = FoodOrganicReplicationRuleCatalog.ROWS;
        assertEquals(60, rows.size());
        assertEquals(240, recipes.size());
        assertEquals(240, recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        assertEquals(60, rows.stream().map(FoodOrganicReplicationRuleCatalog.Row::line).distinct().count());
        var rowByLine = new java.util.HashMap<Integer, FoodOrganicReplicationRuleCatalog.Row>();
        for (var row : rows) rowByLine.put(row.line(), row);
        int[] versionCounts = new int[4];
        for (var recipe : recipes) {
            String path = recipe.id().value().path();
            int version = Integer.parseInt(path.substring(path.lastIndexOf("_r") + 2)) - 1;
            versionCounts[version]++;
            int line = Integer.parseInt(path.substring(path.indexOf("source_") + 7, path.indexOf("_r")));
            var row = rowByLine.get(line);
            assertEquals(StarterRecipeMaps.REPLICATOR, recipe.recipeMapId());
            assertEquals(0, recipe.selector());
            assertEquals(256, recipe.durationTicks());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(row.output().itemId(), recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(2, recipe.itemInputs().size());
            assertCatalyst(recipe.itemInputs().get(0), row.tagA());
            assertCatalyst(recipe.itemInputs().get(1), row.tagB());
            long expectedEu = version < 2 ? 16 : 256;
            assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, expectedEu), recipe.energy());
            assertEquals(expectedFluids(version), recipe.fluidInputs());
            assertTrue(recipe.fluidOutputs().isEmpty());
        }
        assertEquals(List.of(60, 60, 60, 60), java.util.Arrays.stream(versionCounts).boxed().toList());
        var sources = FoodOrganicReplicationRuleCatalog.sources();
        assertEquals(240, sources.size());
        for (var recipe : recipes) {
            var source = sources.get(recipe.id());
            assertEquals("RM.replicateOrganic", source.legacySymbol());
            assertTrue(source.legacyFile().endsWith("gregtech/items/MultiItemFood.java"));
            assertEquals(FoodRecipeSource.PINNED_COMMIT, source.legacyCommit());
            assertTrue(source.legacyLines().matches("\\d+"));
        }
    }

    @Test
    void replicatorLookupRequiresBothSelectorTagsAndConsumesNeither() {
        var index = new UniversalRecipeIndex(FoodOrganicReplicationRuleCatalog.all());
        var matched = index.find(StarterRecipeMaps.REPLICATOR, List.of(tag(4), tag(9)),
            List.of(fluid("neutralmatter", 1), fluid("chargedmatter", 1), fluid("biomass", 1000)),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow();
        assertEquals("gt6modern:standalone_multi_item_food_50",
            matched.recipe().itemOutputs().getFirst().itemId().toString());
        assertEquals(2, matched.itemAllocations().size());
        assertTrue(matched.itemAllocations().stream().allMatch(allocation -> allocation.consumedCount() == 0));
        assertTrue(index.find(StarterRecipeMaps.REPLICATOR, List.of(tag(4)),
            List.of(fluid("neutralmatter", 1), fluid("chargedmatter", 1), fluid("biomass", 1000)),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.REPLICATOR, List.of(tag(7), tag(8)),
            List.of(fluid("neutralmatter", 1), fluid("chargedmatter", 1), fluid("biomass", 1000)),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.REPLICATOR, List.of(tag(4), tag(9)),
            List.of(fluid("ic2uumatter", 10), fluid("biomass", 1000)),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    @Test
    void cropOutputsKeepLegacyItemsAndPlantFormsAndUniformSourceRowSet() {
        var byLine = new java.util.HashMap<Integer, List<UniversalProcessingRecipe>>();
        for (var recipe : FoodOrganicReplicationRuleCatalog.all()) {
            String path = recipe.id().value().path();
            int line = Integer.parseInt(path.substring(path.indexOf("source_") + 7, path.indexOf("_r")));
            byLine.computeIfAbsent(line, key -> new java.util.ArrayList<>()).add(recipe);
        }
        assertEquals(60, byLine.keySet().size());
        assertEquals(Set.of(61, 62, 63, 64, 65, 66, 100, 101, 105, 120, 275, 281, 286, 292, 300, 301,
            308, 313, 317, 321, 325, 332, 337, 342, 381, 386, 392, 396, 400, 404, 408, 412, 416, 420,
            424, 428, 432, 439, 446, 453, 460, 464, 469, 473, 478, 483, 487, 943, 944, 945, 946, 947,
            949, 950, 951, 961, 962, 963, 964, 966), new HashSet<>(byLine.keySet()));
        assertEquals("minecraft:wheat", outputId(byLine.get(62).getFirst()));
        assertEquals("gt6modern:standalone_multi_item_food_12050", outputId(byLine.get(105).getFirst()));
        assertEquals("minecraft:pumpkin", outputId(byLine.get(381).getFirst()));
        assertEquals("minecraft:melon", outputId(byLine.get(464).getFirst()));
        assertEquals("minecraft:cocoa_beans", outputId(byLine.get(966).getFirst()));
        var wart = byLine.get(946).getFirst().itemOutputs().getFirst();
        assertEquals("gt6modern:form_plant_gt_wart", wart.itemId().toString());
        assertEquals(Map.of(MaterialFormKeys.materialIdComponent(),
            MaterialFormKeys.quotedMaterialId(MaterialId.gt6Modern("milk"))), wart.components());
        var blossom = byLine.get(950).getFirst().itemOutputs().getFirst();
        assertEquals("gt6modern:form_plant_gt_blossom", blossom.itemId().toString());
        assertEquals(MaterialFormKeys.quotedMaterialId(MaterialId.gt6Modern("mint")),
            blossom.components().get(MaterialFormKeys.materialIdComponent()));
        long duplicatePair = FoodOrganicReplicationRuleCatalog.ROWS.stream()
            .filter(row -> row.tagA() == 4 && row.tagB() == 9).count();
        assertEquals(2, duplicatePair);
        assertFalse(byLine.get(308).isEmpty());
        assertTrue(byLine.get(308).getFirst().id().value().path().compareTo(
            byLine.get(332).getFirst().id().value().path()) < 0);
    }

    private static void assertCatalyst(RecipeIngredient ingredient, int tag) {
        assertEquals(0, ingredient.itemCount());
        assertTrue(ingredient.selector() instanceof RecipeItemSelector.Item);
        var selector = (RecipeItemSelector.Item) ingredient.selector();
        assertEquals(SELECTOR_TAG, selector.itemId());
        assertEquals(Map.of(SELECTOR_COMPONENT, Integer.toString(tag)), selector.components());
    }

    private static List<FluidVolume> expectedFluids(int version) {
        var neutral = fluid("neutralmatter", 1);
        var charged = fluid("chargedmatter", 1);
        var biomass = fluid("biomass", 1000);
        var ic2biomass = fluid("ic2biomass", 1000);
        var uum = fluid("ic2uumatter", 10);
        return switch (version) {
            case 0 -> List.of(neutral, charged, biomass);
            case 1 -> List.of(neutral, charged, ic2biomass);
            case 2 -> List.of(uum, biomass);
            default -> List.of(uum, ic2biomass);
        };
    }

    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.gt6Modern(id), amount);
    }

    private static RecipeItemStack tag(int configuration) {
        Map<NamespacedId, String> components = Map.of(SELECTOR_COMPONENT, Integer.toString(configuration));
        return new RecipeItemStack(SELECTOR_TAG, 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), java.util.Optional.empty());
    }

    private static String outputId(UniversalProcessingRecipe recipe) {
        return recipe.itemOutputs().getFirst().itemId().toString();
    }
}
