// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherMiscMixerRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Consumer contract for the reachable expansion of Other477-635's 111 Mixer calls. */
class OtherMiscMixerConsumptionTest {
    private static final Pattern SOURCE_LINE = Pattern.compile("/source_(\\d{4})/");
    private static final Set<Integer> REACHABLE_LINES = Set.of(
        477, 478, 479, 480, 481, 482, 484, 485, 486, 494,
        497, 498, 499, 502, 503, 504, 506, 507, 508, 511, 512, 513, 516, 517, 518,
        522, 523, 524, 525, 526, 527, 528, 529, 530, 531, 532, 533, 534, 535, 536, 537,
        539, 540, 541, 542, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554,
        556, 557, 559, 560, 561, 562, 564, 565,
        570, 571, 572, 573, 574, 575, 576, 577, 578, 579,
        583, 584, 585, 586, 587, 588, 589, 590, 591,
        611, 612, 613, 614, 615, 616, 617, 618, 619, 622, 623, 624, 626, 628, 629, 631, 635);

    @Test
    void everyReachableSourceCallKeepsTheMixerMachineContract() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        assertFalse(recipes.isEmpty());
        assertEquals(REACHABLE_LINES, recipes.stream().map(OtherMiscMixerConsumptionTest::sourceLine)
            .collect(java.util.stream.Collectors.toSet()));
        assertEquals(recipes.size(), recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        for (var recipe : recipes) {
            assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId(), recipe.id().toString());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16), recipe.energy(),
                recipe.id().toString());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags(), recipe.id().toString());
            assertEquals(0, recipe.specialValue(), recipe.id().toString());
            assertEquals(0, recipe.selector(), recipe.id().toString());
            assertFalse(recipe.itemInputs().isEmpty() && recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertFalse(recipe.itemOutputs().isEmpty() && recipe.fluidOutputs().isEmpty(), recipe.id().toString());
        }
    }

    @Test
    void wholeSmallAndTinyDustCallsUseCurrentCanonicalFormUnits() {
        assertDustRecipe(506, "silver", "iodine", "silver_iodide", "dust", 1, 2);
        assertDustRecipe(507, "silver", "iodine", "silver_iodide", "dust_small", 1, 2);
        assertDustRecipe(508, "silver", "iodine", "silver_iodide", "dust_tiny", 1, 2);
    }

    @Test
    void dyeOilCfoamAndDyeCombinationLoopsPreserveFluidRatios() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        var sunflower = recipes.stream().filter(recipe -> sourceLine(recipe) == 477).toList();
        assertEquals(36, sunflower.size(), "16 water + 16 flower + four owned source additions");
        var redWater = sunflower.stream().filter(recipe -> recipe.fluidInputs().equals(List.of(
            fluid("gt6modern:dye_watermixed_red", 1500), fluid("gt6modern:sunflower_oil", 20)))).toList();
        assertEquals(1, redWater.size());
        assertEquals(List.of(fluid("gt6modern:dye_chemical_red", 2000)), redWater.getFirst().fluidOutputs());

        var cfoam = recipes.stream().filter(recipe -> sourceLine(recipe) == 484).toList();
        assertEquals(16, cfoam.size());
        assertTrue(cfoam.stream().anyMatch(recipe -> recipe.fluidInputs().equals(List.of(
            fluid("gt6modern:dye_chemical_blue", 111), fluid("gt6modern:ic2constructionfoam", 100)))
            && recipe.fluidOutputs().equals(List.of(fluid("gt6modern:cfoam_blue", 100)))));

        for (String family : List.of("watermixed", "flower", "chemical")) {
            var recipe = recipes.stream().filter(candidate -> sourceLine(candidate) == 583
                && candidate.fluidInputs().equals(List.of(fluid("gt6modern:dye_" + family + "_red", 1000),
                    fluid("gt6modern:dye_" + family + "_blue", 1000)))).findFirst().orElseThrow();
            assertEquals(List.of(fluid("gt6modern:dye_" + family + "_purple", 2000)), recipe.fluidOutputs());
            assertEquals(64, recipe.durationTicks());
        }
    }

    @Test
    void lubricantRowsEmitOnlyCatalogedOilsAndKeepLiteralVolumes() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        assertEquals(2, recipes.stream().filter(recipe -> sourceLine(recipe) == 611).count());
        var talc = recipes.stream().filter(recipe -> sourceLine(recipe) == 611
            && recipe.itemInputs().getFirst().selector().equals(
                new RecipeItemSelector.CatalogMaterial(material("MT.Talc"), "dust"))).findFirst().orElseThrow();
        assertEquals(List.of(fluid("gt6modern:hotfryingoil", 1000)), talc.fluidInputs());
        assertEquals(List.of(fluid("gt6modern:lubricant", 1000)), talc.fluidOutputs());
        assertTrue(Set.of(620, 621, 625, 627, 630).stream()
            .noneMatch(line -> recipes.stream().anyMatch(recipe -> sourceLine(recipe) == line)));
    }

    @Test
    void wholeDustAndNetherQuartzUnificationUseOwnedVanillaCarriers() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        var clay = recipes.stream().filter(recipe -> sourceLine(recipe) == 494).findFirst().orElseThrow();
        assertItemSelector(clay.itemInputs().getFirst(), "minecraft:redstone", 1);

        var glowstone = recipes.stream().filter(recipe -> sourceLine(recipe) == 502)
            .flatMap(recipe -> recipe.itemInputs().stream())
            .filter(input -> input.selector() instanceof RecipeItemSelector.Item item
                && item.itemId().toString().equals("minecraft:glowstone_dust"))
            .findFirst().orElseThrow();
        assertEquals(1, glowstone.itemCount());

        var quartz = recipes.stream().filter(recipe -> sourceLine(recipe) == 516)
            .flatMap(recipe -> recipe.itemInputs().stream())
            .filter(input -> input.selector() instanceof RecipeItemSelector.Item item
                && item.itemId().toString().equals("minecraft:quartz"))
            .findFirst().orElseThrow();
        assertEquals(1, quartz.itemCount());

        assertGunpowderOutputs(recipes, Set.of(522, 523, 524, 525, 526, 527, 528, 529),
            "minecraft:gunpowder", 3);
        assertGunpowderOutputs(recipes, Set.of(539, 540, 541, 542, 543, 544, 545, 546),
            "minecraft:gunpowder", 4);
        assertGunpowderOutputs(recipes, Set.of(547, 548, 549, 550), "minecraft:gunpowder", 1);
        assertCatalogGunpowderOutputs(recipes, Set.of(530, 531, 532, 533), "dust_small", 3);
        assertCatalogGunpowderOutputs(recipes, Set.of(534, 535, 536, 537), "dust_tiny", 3);
        assertCatalogGunpowderOutputs(recipes, Set.of(551, 552, 553, 554), "dust_tiny", 4);

        var redstoneSmall = recipes.stream().filter(recipe -> sourceLine(recipe) == 503).findFirst().orElseThrow();
        assertCatalogSelectorPresent(redstoneSmall, "MT.Redstone", "dust_small", 1);
        var redstoneTiny = recipes.stream().filter(recipe -> sourceLine(recipe) == 504).findFirst().orElseThrow();
        assertCatalogSelectorPresent(redstoneTiny, "MT.Redstone", "dust_tiny", 1);
        var fourRedstone = recipes.stream().filter(recipe -> sourceLine(recipe) == 561).findFirst().orElseThrow();
        assertItemSelector(fourRedstone.itemInputs().getFirst(), "minecraft:redstone", 4);
    }

    @Test
    void blazeNativeTinyPowderIsConsumedThroughItsExactVanillaProvider() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        var blazeLines = Set.of(522, 523, 524, 525, 539, 540, 541, 542, 565);
        var matches = recipes.stream()
            .filter(recipe -> blazeLines.contains(sourceLine(recipe))).toList();
        assertEquals(blazeLines, matches.stream()
            .map(OtherMiscMixerConsumptionTest::sourceLine)
            .collect(java.util.stream.Collectors.toSet()));
        for (var recipe : matches) {
            var blaze = recipe.itemInputs().stream()
                .filter(input -> input.selector() instanceof RecipeItemSelector.Item item
                    && item.itemId().toString().equals("minecraft:blaze_powder"))
                .findFirst().orElseThrow(() -> new AssertionError(
                    "no native blaze_powder input: " + recipe.id()));
            assertEquals(1, blaze.itemCount(), recipe.id().toString());
            assertItemSelector(blaze, "minecraft:blaze_powder", 1);
            var physical = recipe.itemInputs().stream()
                .map(input -> actual(input.selector(), input.itemCount())).toList();
            assertTrue(UniversalRecipeMatcher.match(recipe, physical, recipe.fluidInputs()).isPresent(),
                recipe.id().toString());
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> new RecipeItemSelector.CatalogMaterial(material("MT.Blaze"), "dust_tiny"));
    }

    @Test
    void roadStripeCallUsesTheReachableMetaZeroRailCarrier() {
        var recipe = OtherMiscMixerRuleDefinitions.all().stream()
            .filter(candidate -> sourceLine(candidate) == 635).findFirst().orElseThrow();
        assertEquals(List.of(
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(material("MT.Glass"), "dust"), 1),
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(material("MT.Asphalt"), "dust"), 1)),
            recipe.itemInputs());
        assertEquals(List.of(fluid("gt6modern:latex", 1000), fluid("gt6modern:dye_chemical_white", 1000)),
            recipe.fluidInputs());
        assertEquals(1, recipe.itemOutputs().size());
        assertEquals("gt6modern:rail_road", recipe.itemOutputs().getFirst().itemId().toString());
        assertEquals(4, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(64, recipe.durationTicks());
    }

    @Test
    void everyDefinitionMatchesActualCatalogOrVanillaInputStacks() {
        for (var recipe : OtherMiscMixerRuleDefinitions.all()) {
            var physical = recipe.itemInputs().stream().map(input -> actual(input.selector(), input.itemCount())).toList();
            assertTrue(UniversalRecipeMatcher.match(recipe, physical, recipe.fluidInputs()).isPresent(),
                recipe.id().toString());
            for (var input : recipe.itemInputs()) {
                assertTrue(input.selector() instanceof RecipeItemSelector.CatalogMaterial
                    || input.selector() instanceof RecipeItemSelector.Item, recipe.id().toString());
            }
        }
    }

    private static void assertDustRecipe(int line, String first, String second, String output,
            String form, long inputCount, long outputCount) {
        var matching = OtherMiscMixerRuleDefinitions.all().stream()
            .filter(recipe -> sourceLine(recipe) == line).toList();
        assertEquals(1, matching.size());
        var recipe = matching.getFirst();
        assertEquals(List.of(
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern(first), form), inputCount),
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern(second), form), inputCount)),
            recipe.itemInputs());
        var expectedOutput = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(output), form, outputCount)
            .orElseThrow();
        assertEquals(List.of(expectedOutput), recipe.itemOutputs());
        assertEquals(List.of(10000), recipe.outputChances());
        assertEquals(16, recipe.durationTicks());
    }

    private static void assertGunpowderOutputs(List<UniversalProcessingRecipe> recipes, Set<Integer> lines,
            String itemId, long count) {
        var matching = recipes.stream().filter(recipe -> lines.contains(sourceLine(recipe))).toList();
        assertFalse(matching.isEmpty());
        for (var recipe : matching) {
            assertEquals(1, recipe.itemOutputs().size(), recipe.id().toString());
            var output = recipe.itemOutputs().getFirst();
            assertEquals(itemId, output.itemId().toString(), recipe.id().toString());
            assertEquals(count, output.itemCount(), recipe.id().toString());
            assertTrue(output.components().isEmpty(), recipe.id().toString());
        }
    }

    private static void assertCatalogGunpowderOutputs(List<UniversalProcessingRecipe> recipes,
            Set<Integer> lines, String form, long count) {
        var matching = recipes.stream().filter(recipe -> lines.contains(sourceLine(recipe))).toList();
        assertFalse(matching.isEmpty());
        var expected = CatalogRecipeFormResolver.resolve(material("MT.Gunpowder"), form, count).orElseThrow();
        for (var recipe : matching) assertEquals(List.of(expected), recipe.itemOutputs(), recipe.id().toString());
    }

    private static void assertItemSelector(RecipeIngredient input, String itemId, long count) {
        var selector = assertInstanceOf(RecipeItemSelector.Item.class, input.selector());
        assertEquals(itemId, selector.itemId().toString());
        assertTrue(selector.components().isEmpty());
        assertEquals(count, input.itemCount());
    }

    private static void assertCatalogSelectorPresent(UniversalProcessingRecipe recipe, String legacyMaterial,
            String form, long count) {
        var expected = new RecipeIngredient(
            new RecipeItemSelector.CatalogMaterial(material(legacyMaterial), form), count);
        assertTrue(recipe.itemInputs().contains(expected), recipe.id().toString());
    }

    private static RecipeItemStack actual(RecipeItemSelector selector, long count) {
        if (selector instanceof RecipeItemSelector.CatalogMaterial material) {
            return CatalogRecipeFormResolver.resolve(material.materialId(), material.formPath(), count).orElseThrow();
        }
        var item = assertInstanceOf(RecipeItemSelector.Item.class, selector);
        return new RecipeItemStack(item.itemId(), count, Set.of(), item.components(),
            new RecipeComponentPatch(item.components(), Set.of()), Optional.empty());
    }

    private static MaterialId material(String legacySymbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(legacySymbol).orElseThrow().id();
    }

    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id), amount);
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        var matcher = SOURCE_LINE.matcher(recipe.id().toString());
        assertTrue(matcher.find(), recipe.id().toString());
        return Integer.parseInt(matcher.group(1));
    }
}
