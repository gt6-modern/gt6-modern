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
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherEarlyMachineRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Consumer contract for Other149-166 and the direct machine calls in Other225-395. */
class OtherEarlyMachineConsumptionTest {
    private static final Pattern SOURCE_LINE = Pattern.compile("/source_(\\d{4})/");

    @Test
    void everyCurrentDefinitionKeepsItsSourceMachineEnergyAndFlags() {
        var recipes = OtherEarlyMachineRuleDefinitions.all();
        assertFalse(recipes.isEmpty());
        assertEquals(recipes.size(), recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        assertEquals(OtherEarlyMachineRuleDefinitions.REACHABLE_SOURCE_LINES,
            recipes.stream().map(OtherEarlyMachineConsumptionTest::sourceLine)
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(Set.of(226, 227), OtherEarlyMachineRuleDefinitions.CONDITIONAL_UNAVAILABLE_SOURCE_LINES);
        assertEquals(Set.of(322, 323, 327, 329, 331, 333, 335, 337, 339, 341, 343, 345, 347, 349, 351),
            OtherEarlyMachineRuleDefinitions.GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES);

        for (var recipe : recipes) {
            var expected = switch (recipe.recipeMapId().value().path()) {
                case "laser_engraver" -> new EnergyRequirement(StarterEnergyTypes.LIGHT,
                    sourceLine(recipe) >= 158 ? 16 : 256);
                case "bath" -> new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0);
                case "cryo_mixer" -> new EnergyRequirement(StarterEnergyTypes.CRYO, 16);
                case "mixer" -> new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16);
                case "drying" -> new EnergyRequirement(StarterEnergyTypes.HEAT, 16);
                default -> throw new AssertionError("Unexpected early map " + recipe.recipeMapId());
            };
            assertEquals(expected, recipe.energy(), recipe.id().toString());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags(), recipe.id().toString());
            assertEquals(0, recipe.specialValue(), recipe.id().toString());
            assertEquals(0, recipe.selector(), recipe.id().toString());
            assertFalse(recipe.itemInputs().isEmpty() && recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertFalse(recipe.itemOutputs().isEmpty() && recipe.fluidOutputs().isEmpty(), recipe.id().toString());
        }
    }

    @Test
    void laserCallbacksKeepTheRegisteredLensAsANonConsumedColorTag() {
        var copper = at(158).stream().filter(recipe -> recipe.itemInputs().getFirst().selector().equals(
            new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("copper"), "foil"))).findFirst().orElseThrow();
        assertEquals(List.of(
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("copper"), "foil"), 4),
            new RecipeIngredient(new RecipeItemSelector.Tag(NamespacedId.parse("c:lenses/red"), Map.of()), 0)),
            copper.itemInputs());
        assertEquals(List.of(item("gt6modern:standalone_multi_item_technological_30001", 1)), copper.itemOutputs());
        assertMatch(copper, List.of(form("copper", "foil", 4), tagged("c:lenses/red")), List.of());

        var ruby = at(154).getFirst();
        assertEquals(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("ruby"), "plate_gem"),
            ruby.itemInputs().getFirst().selector());
        assertEquals(List.of(item("gt6modern:standalone_multi_item_technological_30402", 1)), ruby.itemOutputs());
        assertMatch(ruby, List.of(form("ruby", "plate_gem", 1), tagged("c:lenses/green")), List.of());
    }

    @Test
    void cryomixerUsesCanonicalTinyDustAndLiteralWaterFractions() {
        var recipe = at(233).stream().filter(candidate -> candidate.fluidInputs().equals(
            List.of(fluid("minecraft:water", 250)))).findFirst().orElseThrow();
        assertEquals(List.of(
            new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:redstone"), Map.of()), 1),
            ingredient("blizz", "dust_tiny", 1),
            ingredient("sodium_nitrate", "dust", 1)), recipe.itemInputs());
        assertEquals(List.of(form("cryotheum", "dust", 2)), recipe.itemOutputs());
        assertEquals(32, recipe.durationTicks());
        assertMatch(recipe, List.of(item("minecraft:redstone", 1), form("blizz", "dust_tiny", 1),
            form("sodium_nitrate", "dust", 1)), List.of(fluid("minecraft:water", 250)));
    }

    @Test
    void waterLoopExpandsFourSourceFluidsWithoutDuplicatingTheInvariantSkyStoneCall() {
        assertEquals(Set.of(
            FluidId.parse("minecraft:water"),
            FluidId.parse("gt6modern:potion_mineralwater"),
            FluidId.parse("gt6modern:distilled_water"),
            FluidId.parse("gt6modern:spectral_dew")),
            at(231).stream().map(recipe -> recipe.fluidInputs().getFirst().fluidId())
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(4, at(231).size());
        assertEquals(1, at(247).size(), "the source call is loop-invariant and has one effective definition");
    }

    @Test
    void literalLVolumesRemainSourceExact() {
        var indigo = at(306).stream().filter(recipe -> recipe.fluidInputs().equals(
            List.of(fluid("minecraft:water", 144)))).findFirst().orElseThrow();
        assertEquals(List.of(ingredient("indigo", "dust_tiny", 1)), indigo.itemInputs());
        assertEquals(List.of(fluid("gt6modern:indigo", 144)), indigo.fluidOutputs());

        var concrete = at(311).stream().filter(recipe -> recipe.fluidInputs().equals(
            List.of(fluid("minecraft:water", 4500)))).findFirst().orElseThrow();
        assertEquals(List.of(ingredient("concrete", "block_dust", 1)), concrete.itemInputs());
        assertEquals(List.of(fluid("gt6modern:concrete", 1296)), concrete.fluidOutputs());

    }

    @Test
    void asphaltRowsRetainTheirExactSourceColorDescriptorUntilARealCarrierExists() {
        assertEquals(Map.ofEntries(
            Map.entry(327, "gray"), Map.entry(329, "white"), Map.entry(331, "black"),
            Map.entry(333, "gray"), Map.entry(335, "lightgray"), Map.entry(337, "lightblue"),
            Map.entry(339, "lime"), Map.entry(341, "green"), Map.entry(343, "red"),
            Map.entry(345, "yellow"), Map.entry(347, "orange"), Map.entry(349, "pink"),
            Map.entry(351, "brown")), OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE);
        assertTrue(OtherEarlyMachineRuleDefinitions.GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES.stream()
            .allMatch(line -> at(line).isEmpty()));
        assertTrue(java.util.Collections.disjoint(
            OtherEarlyMachineRuleDefinitions.CONDITIONAL_UNAVAILABLE_SOURCE_LINES,
            OtherEarlyMachineRuleDefinitions.GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES));
        assertEquals(144, OtherEarlyMachineRuleDefinitions.ASPHALT_MATERIAL_UNIT_MB,
            "MT.Asphalt.liquid(U,T) follows the current material-fluid unit, not legacy L");
    }

    @Test
    void dryingRowsRetainExactSourceOutputsUntilColorVariantsAreRepresentable() {
        assertEquals(Map.of(
            322, "BlocksGT.ConcreteReinforced/DYE_INDEX_LightGray",
            323, "BlocksGT.Concrete/DYE_INDEX_LightGray"),
            OtherEarlyMachineRuleDefinitions.CONCRETE_OUTPUT_BY_SOURCE_LINE);
        assertTrue(at(322).isEmpty());
        assertTrue(at(323).isEmpty());
    }

    private static void assertMatch(UniversalProcessingRecipe recipe, List<RecipeItemStack> items,
            List<FluidVolume> fluids) {
        assertTrue(UniversalRecipeMatcher.match(recipe, items, fluids).isPresent(), recipe.id().toString());
    }

    private static List<UniversalProcessingRecipe> at(int line) {
        return OtherEarlyMachineRuleDefinitions.all().stream()
            .filter(recipe -> sourceLine(recipe) == line).toList();
    }

    private static RecipeIngredient ingredient(String material, String form, long count) {
        return new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern(material), form), count);
    }

    private static RecipeItemStack form(String material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack tagged(String tag) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:test_lens"), 1,
            Set.of(NamespacedId.parse(tag)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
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
