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
        // The catalog maps legacy WATER to FluidTags.WATER and every other legacy family to
        // "legacy/<name>" (CompleteFluidCatalog.fluidTag), so the water family must be expanded
        // through the constant rather than through a legacy/water tag that no fluid carries.
        java.util.function.Function<String, org.gt6modern.core.fluid.FluidTag> familyTag = family ->
            family.equals("water")
                ? org.gt6modern.core.fluid.FluidTags.WATER
                : org.gt6modern.core.fluid.FluidTag.gt6Modern("legacy/" + family);
        for (String family : List.of("water", "milk", "juice", "honey")) {
            var tag = familyTag.apply(family);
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
        "baleGrass", "1088|6fa30899fd1814a04ef370e0df82a77fa08781601df7cf4f5a14891103e8783d",
        "cropRice", "1088|e8259de9face63e64a1e8a37bcc4e55588264d96f20ef7f8ce4b2006b35f87b8",
        "cropPotato", "1024|00eb92c3ffd987c369e7888328744d982be075af01890d4ad8a91428f380085d",
        "itemSugar", "1024|00eb92c3ffd987c369e7888328744d982be075af01890d4ad8a91428f380085d",
        "cropHoney", "1024|00eb92c3ffd987c369e7888328744d982be075af01890d4ad8a91428f380085d");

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
    void everyCatalogedWaterFamilyFluidBecomesABiomassCase() {
        var actual = run("baleGrass").values().stream()
            .filter(recipe -> recipe.id().value().path().contains("f05_crop_l122_"))
            .map(recipe -> recipe.fluidInputs().get(0).fluidId())
            .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        var catalog = org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault();
        var waterTagged = catalog.entries().stream()
            .filter(entry -> entry.definition().tags()
                .contains(org.gt6modern.core.fluid.FluidTags.WATER))
            .map(entry -> entry.id())
            .filter(id -> !id.equals(FluidId.parse("minecraft:water")))
            .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        assertFalse(waterTagged.isEmpty(), "the catalog must model the water family");
        assertTrue(actual.containsAll(waterTagged),
            "every cataloged water-family fluid must appear as a biomass input; missing: "
                + waterTagged.stream().filter(id -> !actual.contains(id)).toList());
        // Vanilla water is its own fixed case and must not be duplicated by the family expansion.
        assertEquals(actual.size(), run("baleGrass").values().stream()
            .filter(recipe -> recipe.id().value().path().contains("f05_crop_l122_"))
            .map(recipe -> recipe.fluidInputs().get(0).fluidId())
            .distinct().count(), "one case per distinct input fluid");
    }

}
