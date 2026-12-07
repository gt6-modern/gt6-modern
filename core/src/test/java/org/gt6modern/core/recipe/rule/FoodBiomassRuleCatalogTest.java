// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** Direct coverage for {@link FoodBiomassRuleCatalog} (zero test references): the Crops biomass
 * calls and the RM682-704 fluid helper, driven through the real registration path. */
class FoodBiomassRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_biomass_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodBiomassRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe withInputFluid(Map<RecipeId, UniversalProcessingRecipe> recipes,
            FluidId fluid) {
        return recipes.values().stream()
                .filter(recipe -> recipe.id().value().path().contains("f05_crop_l122_"))
                .filter(recipe -> recipe.fluidInputs().get(0).fluidId().equals(fluid))
                .findFirst().orElseThrow(() -> new AssertionError("missing biomass case " + fluid));
    }

    @Test
    void baleGrassFeedsEveryFluidCaseThroughTheFermenter() {
        var baleRows = run("baleGrass").values().stream()
                .filter(recipe -> recipe.id().value().path().contains("f05_crop_l122_"))
                .toList();
        assertFalse(baleRows.isEmpty(), "the baleGrass call must produce biomass cases");
        for (var recipe : baleRows) {
            assertEquals(StarterRecipeMaps.FERMENTER, recipe.recipeMapId());
            assertTrue(recipe.id().value().path().startsWith("fermenter/f05_crop_l122_legacy_oredict_bale_grass"),
                    recipe.id().value().path());
            assertEquals(1, recipe.itemInputs().size());
            assertTrue(recipe.itemOutputs().isEmpty());
            assertEquals(1, recipe.fluidInputs().size());
            assertEquals(1080L, recipe.fluidInputs().get(0).amountMb(), "1080 / size");
            assertEquals(1, recipe.fluidOutputs().size());
            assertEquals(FluidId.gt6Modern("ic2biomass"), recipe.fluidOutputs().get(0).fluidId());
            assertEquals(16L, recipe.energy().unitsPerTick());
        }
        var expected = new java.util.TreeSet<String>();
        expectedFixed().forEach(fluid -> expected.add(fluid.toString()));
        var catalog = org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault();
        var golden = new java.util.HashSet<org.gt6modern.core.fluid.FluidId>();
        for (String legacy : List.of("potion.idunsapplejuice", "potion.goldenapplejuice", "goldencarrotjuice")) {
            golden.add(catalog.resolveLegacyName(legacy).orElseThrow().id());
        }
        // RM682-704 loops milk/juice/honey over catalog families; the water family has no catalog
        // member (vanilla water is registered as its own fixed case), so it contributes nothing here.
        for (String family : List.of("milk", "juice", "honey")) {
            var tag = org.gt6modern.core.fluid.FluidTag.gt6Modern("legacy/" + family);
            for (var entry : catalog.entries()) {
                if (entry.definition().tags().contains(tag) && !golden.contains(entry.id())) {
                    expected.add(entry.id().toString());
                }
            }
        }
        var actual = baleRows.stream().map(recipe -> recipe.fluidInputs().get(0).fluidId().toString())
                .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        assertEquals(expected, actual, "every RM682-704 fluid case must appear exactly once");
        assertEquals(baleRows.size(), actual.size(), "one recipe per distinct input fluid");
    }

    private static java.util.List<org.gt6modern.core.fluid.FluidId> expectedFixed() {
        return List.of(FluidId.gt6Modern("rottendrink"), FluidId.gt6Modern("mushroomsoup"),
                FluidId.parse("minecraft:water"), FluidId.gt6Modern("potion_mineralwater"),
                FluidId.gt6Modern("potion_idunsapplejuice"), FluidId.gt6Modern("potion_goldenapplejuice"),
                FluidId.gt6Modern("goldencarrotjuice"), FluidId.gt6Modern("honeydew"),
                FluidId.gt6Modern("royaljelly"));
    }
    @Test
    void waterCaseScalesByTheSourceFactor() {
        var water = withInputFluid(run("baleGrass"), FluidId.parse("minecraft:water"));
        assertEquals(1080L, water.fluidOutputs().get(0).amountMb());
        assertEquals(256L, water.durationTicks(), "64 ticks * factor 4 / size 1");
    }

    @Test
    void rottendrinkCaseScalesByTheSourceFactor() {
        var rot = withInputFluid(run("baleGrass"), FluidId.gt6Modern("rottendrink"));
        assertEquals(3240L, rot.fluidOutputs().get(0).amountMb());
        assertEquals(128L, rot.durationTicks(), "64 ticks * factor 2 / size 1");
    }

    private static final Map<String, String> EXPECTED = Map.of(
        "baleGrass", "1003|f16b7e66d629b6d71a34bf67cba0e24e6ec26bd5f3f7a5a07ff423fd837b88c0",
        "cropRice", "1003|fe4ed58de4d789af96abb0ddc51cf32eea2b0ea7f28578db84079926eec6aa78",
        "cropPotato", "944|bda2d93ac1f19c3493e8548aee31f69cfeff61e9d829f599167bda8144590749",
        "itemSugar", "944|bda2d93ac1f19c3493e8548aee31f69cfeff61e9d829f599167bda8144590749",
        "cropHoney", "944|bda2d93ac1f19c3493e8548aee31f69cfeff61e9d829f599167bda8144590749");

    /** id|map|fluidIn|fluidOut|duration|energyType:units, sorted with C collation. */
    private static String canonical(Map<RecipeId, UniversalProcessingRecipe> recipes) {
        return recipes.values().stream()
            .map(r -> r.id().value().path() + "|" + r.recipeMapId().value().path() + "|"
                + r.fluidInputs().stream().map(f -> f.fluidId().value().path() + ":" + f.amountMb())
                    .collect(java.util.stream.Collectors.joining(",")) + "|"
                + r.fluidOutputs().stream().map(f -> f.fluidId().value().path() + ":" + f.amountMb())
                    .collect(java.util.stream.Collectors.joining(",")) + "|" + r.durationTicks() + "|"
                + r.energy().energyType().value().path() + ":" + r.energy().unitsPerTick())
            .sorted().collect(java.util.stream.Collectors.joining("\n"));
    }

    @Test
    void everyDrivenTagMatchesItsLockedRowCountAndDigest() throws Exception {
        for (var entry : EXPECTED.entrySet()) {
            var recipes = run(entry.getKey());
            String[] cells = entry.getValue().split("\\|", -1);
            assertEquals(Integer.parseInt(cells[0]), recipes.size(), "row count for " + entry.getKey());
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(canonical(recipes).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format("%02x", value));
            assertEquals(cells[1], hex.toString(),
                "every fluid identity/amount, duration and energy for " + entry.getKey());
        }
    }

    @Test
    void theWaterFamilyExpandsToFiftyNineCatalogedFluids() {
        var water = run("baleGrass").values().stream()
            .flatMap(recipe -> recipe.fluidInputs().stream())
            .map(fluid -> fluid.fluidId().value().path()).distinct().sorted().toList();
        assertEquals(59, water.size(), "the modern water family expansion size");
        assertTrue(water.contains("water"), water.toString());
        assertTrue(water.contains("honey"), water.toString());
        assertTrue(water.contains("juice"), water.toString());
        // NOTE: neither `ice` nor the GT6-only waters (distilled_water, riverwater,
        // spectral_dew, watergeothermal) are members of the modern water family; see the PR thread.
    }
}
