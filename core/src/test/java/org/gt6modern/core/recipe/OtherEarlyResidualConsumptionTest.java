// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherEarlyResidualRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Consumer contract for the 28 residual Other109-218 source calls. */
class OtherEarlyResidualConsumptionTest {
    private static final Pattern SOURCE_LINE = Pattern.compile("/source_(\\d{4})/");

    @Test
    void allOwnedCallsUseTheExpectedMachineFamiliesAndRemainUniquelyAddressable() {
        var recipes = OtherEarlyResidualRuleDefinitions.all();
        assertFalse(recipes.isEmpty());
        assertEquals(OtherEarlyResidualRuleDefinitions.OWNED_SOURCE_LINES,
            recipes.stream().map(OtherEarlyResidualConsumptionTest::sourceLine)
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(recipes.size(), recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        for (var recipe : recipes) {
            assertEquals(expectedMap(sourceLine(recipe)), recipe.recipeMapId(), recipe.id().toString());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags(), recipe.id().toString());
            assertEquals(0, recipe.specialValue(), recipe.id().toString());
            assertFalse(recipe.itemInputs().isEmpty() && recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertFalse(recipe.itemOutputs().isEmpty() && recipe.fluidOutputs().isEmpty(), recipe.id().toString());
        }
    }

    @Test
    void copperSapphireDiamondAndGlowstoneRowsPreserveMaterialRatios() {
        var whole = only(109);
        assertItem(whole.itemInputs().get(1), "minecraft:redstone", 1);
        assertCatalog(whole.itemInputs().getFirst(), "MT.Cu", "dust", 1);
        assertEquals(List.of(form("MT.Mingrade", "dust", 2)), whole.itemOutputs());
        assertEquals(64, whole.durationTicks());

        var small = only(110);
        assertCatalog(small.itemInputs().getFirst(), "MT.Cu", "dust_small", 1);
        assertCatalog(small.itemInputs().get(1), "MT.Redstone", "dust_small", 1);
        assertEquals(List.of(form("MT.Mingrade", "dust_small", 2)), small.itemOutputs());
        var tiny = only(111);
        assertCatalog(tiny.itemInputs().getFirst(), "MT.Cu", "dust_tiny", 1);
        assertCatalog(tiny.itemInputs().get(1), "MT.Redstone", "dust_tiny", 1);
        assertEquals(List.of(form("MT.Mingrade", "dust_tiny", 2)), tiny.itemOutputs());

        var sapphireFraction = at(115).getFirst();
        assertCatalog(sapphireFraction.itemInputs().getFirst(), null, "dust_tiny", 4);
        assertCatalog(sapphireFraction.itemInputs().get(1), "MT.Redstone", "dust_tiny", 5);
        assertEquals(List.of(form("MT.EnergiumRed", "dust", 1)), sapphireFraction.itemOutputs());
        var cyanWhole = at(116).getFirst();
        assertCatalog(cyanWhole.itemInputs().get(1), "MT.Nikolite", "dust", 5);
        assertEquals(List.of(form("MT.EnergiumCyan", "dust", 9)), cyanWhole.itemOutputs());

        var refined = at(122).getFirst();
        assertCatalog(refined.itemInputs().getFirst(), "MT.Obsidian", "dust", 1);
        assertEquals(List.of(form("MT.RefinedObsidian", "dust", 1)), refined.itemOutputs());
        var injector = at(123).getFirst();
        assertEquals(List.of(materialFluid("molten.germanium", 1, 1)), injector.fluidInputs());
        assertEquals(List.of(form("MT.RefinedObsidian", "ingot", 1)), injector.itemOutputs());
        var glowstone = at(126).getFirst();
        assertEquals(List.of(materialFluid("molten.germanium", 1, 1)), glowstone.fluidInputs());
        assertEquals(List.of(form("MT.RefinedGlowstone", "ingot", 1)), glowstone.itemOutputs());
    }

    @Test
    void dyeAndResinListenersUseActualRegistrationBoundariesAndLiteralFluids() {
        var dyes = at(139);
        assertEquals(64, dyes.size(), "16 mixable dye tags across the four cataloged waters");
        var redWater = dyes.stream().filter(recipe -> recipe.itemInputs().getFirst().selector().equals(
            new RecipeItemSelector.Tag(NamespacedId.parse("c:dyes/red"), Map.of()))
            && recipe.fluidInputs().equals(List.of(fluid("minecraft:water", 144)))).findFirst().orElseThrow();
        assertEquals(List.of(fluid("gt6modern:dye_watermixed_red", 216)), redWater.fluidOutputs());

        var resin = new RecipeItemSelector.Item(
            NamespacedId.parse("gt6modern:standalone_multi_item_food_12050"), Map.of());
        for (int line : List.of(185, 186, 187, 189, 190)) {
            assertTrue(at(line).stream().allMatch(recipe -> recipe.itemInputs().getFirst().selector().equals(resin)),
                "source " + line);
        }
        assertEquals(List.of(fluid("gt6modern:latex", 72)), only(185).fluidOutputs());
        assertEquals(List.of(fluid("gt6modern:latex", 144)), only(186).fluidOutputs());
        assertEquals(List.of(fluid("gt6modern:latex", 144), fluid("gt6modern:glue", 250)),
            only(187).fluidOutputs());
        assertEquals(4, at(189).size());
        assertEquals(List.of(item("minecraft:sticky_piston", 1)), only(190).itemOutputs());
    }

    @Test
    void clayGrassWoodAndLoomRowsKeepActualCarriersSelectorsAndFractionalUnits() {
        assertTrue(at(193).stream().anyMatch(recipe -> itemSelector(recipe.itemInputs().getFirst())
            .itemId().toString().equals("minecraft:clay_ball")));
        assertTrue(at(193).stream().anyMatch(recipe -> itemSelector(recipe.itemInputs().getFirst())
            .itemId().toString().equals("gt6modern:standalone_multi_item_food_12311")));
        assertTrue(at(196).stream().anyMatch(recipe -> itemSelector(recipe.itemInputs().getFirst())
            .itemId().toString().equals("minecraft:clay")));
        var clay = at(193).getFirst();
        assertItem(clay.itemInputs().get(1), "minecraft:redstone", 1);
        assertCatalog(clay.itemInputs().get(2), "MT.Basalz", "dust_tiny", 1);
        assertEquals(List.of(form("MT.Petrotheum", "dust", 2)), clay.itemOutputs());

        var grass = only(199);
        assertEquals(10, grass.selector());
        assertItem(grass.itemInputs().getFirst(), "gt6modern:standalone_multi_item_food_12001", 7);
        assertEquals(List.of(item("gt6modern:machine/placeable/32013", 1)), grass.itemOutputs());

        var woodTiny = at(202).getFirst();
        assertEquals(List.of(materialFluid("glyceryl", 1, 9)), woodTiny.fluidInputs());
        assertEquals(List.of(form("MT.Dynamite", "dust_tiny", 2)), woodTiny.itemOutputs());
        var woodSmall = at(207).getFirst();
        assertEquals(List.of(materialFluid("glyceryl", 1, 4)), woodSmall.fluidInputs());
        assertEquals(List.of(form("MT.Dynamite", "dust_small", 2)), woodSmall.itemOutputs());
        var woodWhole = at(212).getFirst();
        assertEquals(List.of(materialFluid("glyceryl", 1, 1)), woodWhole.fluidInputs());
        assertEquals(List.of(form("MT.Dynamite", "dust", 2)), woodWhole.itemOutputs());
        assertTrue(at(204).stream().allMatch(recipe -> recipe.itemInputs().getFirst().itemCount() == 9));
        assertTrue(at(209).stream().allMatch(recipe -> recipe.itemInputs().getFirst().itemCount() == 4));
        assertTrue(at(214).stream().allMatch(recipe -> recipe.itemInputs().getFirst().itemCount() == 1));
        for (int line : List.of(204, 209, 214)) {
            assertTrue(at(line).stream().anyMatch(recipe -> recipe.fluidInputs().equals(
                List.of(fluid("gt6modern:distilled_water", 100)))), "distilled source " + line);
            assertTrue(at(line).stream().anyMatch(recipe -> recipe.fluidInputs().equals(
                List.of(fluid("minecraft:water", 125)))), "water source " + line);
        }

        assertTrue(at(217).stream().allMatch(recipe -> recipe.itemInputs().getFirst().selector().equals(
            new RecipeItemSelector.Tag(NamespacedId.parse("minecraft:wool"), Map.of()))
            && recipe.itemOutputs().equals(List.of(item("minecraft:painting", 1)))));
        assertTrue(at(218).stream().allMatch(recipe -> recipe.itemInputs().getFirst().selector().equals(
            new RecipeItemSelector.Item(NamespacedId.parse("minecraft:leather"), Map.of()))
            && recipe.itemOutputs().equals(List.of(item("minecraft:item_frame", 1)))));
    }

    @Test
    void everyCatalogOrNativeInputMatchesAnIndependentPhysicalStack() {
        var recipes = OtherEarlyResidualRuleDefinitions.all();
        assertFalse(recipes.isEmpty());
        for (var recipe : recipes) {
            var physical = recipe.itemInputs().stream().map(input -> actual(input.selector(), input.itemCount())).toList();
            assertTrue(UniversalRecipeMatcher.match(recipe, physical, recipe.fluidInputs()).isPresent(),
                recipe.id().toString());
        }
    }

    private static RecipeMapId expectedMap(int line) {
        if (Set.of(109, 110, 111, 114, 115, 116, 117, 122, 139, 189, 193, 196, 202, 207, 212)
                .contains(line)) return StarterRecipeMaps.MIXER;
        if (Set.of(123, 126, 127).contains(line)) return StarterRecipeMaps.INJECTOR;
        return switch (line) {
            case 185 -> StarterRecipeMaps.JUICER;
            case 186 -> StarterRecipeMaps.SQUEEZER;
            case 187 -> StarterRecipeMaps.CENTRIFUGE;
            case 190 -> StarterRecipeMaps.LAMINATOR;
            case 199, 217, 218 -> StarterRecipeMaps.LOOM;
            case 204, 209, 214 -> StarterRecipeMaps.BATH;
            default -> throw new IllegalArgumentException("unexpected source line " + line);
        };
    }

    private static List<UniversalProcessingRecipe> at(int line) {
        return OtherEarlyResidualRuleDefinitions.all().stream()
            .filter(recipe -> sourceLine(recipe) == line).toList();
    }

    private static UniversalProcessingRecipe only(int line) {
        var matches = at(line);
        assertEquals(1, matches.size(), "source " + line);
        return matches.getFirst();
    }

    private static void assertCatalog(RecipeIngredient ingredient, String symbol, String form, long count) {
        var selector = assertInstanceOf(RecipeItemSelector.CatalogMaterial.class, ingredient.selector());
        if (symbol != null) assertEquals(material(symbol), selector.materialId());
        assertEquals(form, selector.formPath());
        assertEquals(count, ingredient.itemCount());
    }

    private static void assertItem(RecipeIngredient ingredient, String id, long count) {
        var selector = itemSelector(ingredient);
        assertEquals(id, selector.itemId().toString());
        assertTrue(selector.components().isEmpty());
        assertEquals(count, ingredient.itemCount());
    }

    private static RecipeItemSelector.Item itemSelector(RecipeIngredient ingredient) {
        return assertInstanceOf(RecipeItemSelector.Item.class, ingredient.selector());
    }

    private static RecipeItemStack actual(RecipeItemSelector selector, long count) {
        if (selector instanceof RecipeItemSelector.CatalogMaterial material) {
            return CatalogRecipeFormResolver.resolve(material.materialId(), material.formPath(), count).orElseThrow();
        }
        if (selector instanceof RecipeItemSelector.Tag tag) {
            String itemId = tag.tagId().toString().equals("minecraft:wool")
                ? "minecraft:white_wool"
                : "minecraft:" + tag.tagId().path().substring("dyes/".length()) + "_dye";
            return new RecipeItemStack(NamespacedId.parse(itemId), count, Set.of(tag.tagId()), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
        }
        var item = assertInstanceOf(RecipeItemSelector.Item.class, selector);
        return item(item.itemId().toString(), count);
    }

    private static RecipeItemStack form(String symbol, String path, long count) {
        return CatalogRecipeFormResolver.resolve(material(symbol), path, count).orElseThrow();
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static MaterialId material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static FluidVolume materialFluid(String legacyName, long numerator, long denominator) {
        var entry = CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyName).orElseThrow();
        return new FluidVolume(entry.id(), Math.multiplyExact(entry.amountPerMaterialUnitMb(), numerator) / denominator);
    }

    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(org.gt6modern.core.fluid.FluidId.parse(id), amount);
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        var matcher = SOURCE_LINE.matcher(recipe.id().toString());
        assertTrue(matcher.find(), recipe.id().toString());
        return Integer.parseInt(matcher.group(1));
    }
}
