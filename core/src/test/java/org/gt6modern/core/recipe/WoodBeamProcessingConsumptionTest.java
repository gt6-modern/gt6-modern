// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.WoodBeamProcessingRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class WoodBeamProcessingConsumptionTest {
    private static final RecipeMapId CUTTER = StarterRecipeMaps.CUTTER;
    private static final RecipeMapId LATHE = StarterRecipeMaps.LATHE;
    private static final RecipeMapId COKE_OVEN = StarterRecipeMaps.COKE_OVEN;

    @Test
    void allThirtyFourUnconditionalBeamEntriesReachCutterLatheAndCokeOven() {
        var recipes = WoodBeamProcessingRuleDefinitions.all();
        assertEquals(170, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(CUTTER)).count(),
            "Woods192: 34 unconditional beams multiplied by Water/SpDew/MnWtr/DistW/Lubricant");
        assertEquals(34, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(LATHE)).count(),
            "Woods193: one lathe recipe per owned beam identity");
        assertEquals(34, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(COKE_OVEN)).count(),
            "Woods197-200: every owned beam has positive charcoal or creosote output");
        assertFalse(recipes.stream().anyMatch(recipe -> recipe.id().toString().contains("/beam_3/")),
            "TC/TF/Aether Beam3 dictionary entries remain guarded rather than invented as internal planks10-13");
    }

    @Test
    void rubberSlotKeepsDifferentNormalAndFireproofConstructorSemantics() {
        var index = new UniversalRecipeIndex(WoodBeamProcessingRuleDefinitions.all());
        var normal = index.findMachineDriven(LATHE, 0, List.of(palette("beam_2", 2, 1)), List.of(), 16)
            .orElseThrow().recipe();
        assertEquals(List.of(form("stick_long", "wood_rubber", 2), form("dust", "wood_rubber", 1)),
            normal.itemOutputs(), "LoaderWoodDictionary175 explicitly supplies Rubber and stickLathe2");

        var fireproof = index.findMachineDriven(LATHE, 0,
            List.of(palette("beam_2_fireproof", 2, 1)), List.of(), 16).orElseThrow().recipe();
        assertEquals(List.of(form("stick_long", "junglewood", 5), form("dust", "junglewood", 1)),
            fireproof.itemOutputs(), "line176 short constructor inherits the Jungle plank material and defaults");
    }

    @Test
    void willowBeamPreservesVariantYieldsByproductsAndExactMachineCosts() {
        var index = new UniversalRecipeIndex(WoodBeamProcessingRuleDefinitions.all());
        var beam = palette("beam_a", 2, 1);

        var water = new FluidVolume(FluidId.parse("minecraft:water"), 16);
        var saw = index.findMachineDriven(CUTTER, 0, List.of(beam), List.of(water), 16);
        assertTrue(saw.isPresent(), "Woods192/RM.sawing must expand the exact Water branch");
        assertEquals(List.of(palette("planks", 2, 7), form("dust", "willow", 1)),
            saw.orElseThrow().recipe().itemOutputs());
        assertEquals(512, saw.orElseThrow().recipe().durationTicks());
        assertEquals(List.of(water), saw.orElseThrow().consumedFluids());

        var lathe = index.findMachineDriven(LATHE, 0, List.of(beam), List.of(), 16);
        assertTrue(lathe.isPresent());
        assertEquals(List.of(form("stick_long", "willow", 5), form("dust", "willow", 1)),
            lathe.orElseThrow().recipe().itemOutputs());
        assertEquals(80, lathe.orElseThrow().recipe().durationTicks());

        var coke = index.findMachineDriven(COKE_OVEN, 0, List.of(beam), List.of(), 0);
        assertTrue(coke.isPresent());
        assertEquals(List.of(exact("minecraft:charcoal", 1), exact("minecraft:charcoal", 1)),
            coke.orElseThrow().recipe().itemOutputs());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:creosote"), 400)),
            coke.orElseThrow().recipe().fluidOutputs());
        assertEquals(3600, coke.orElseThrow().recipe().durationTicks());
    }

    private static RecipeItemStack form(String form, String material, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack exact(String item, long count) {
        return new RecipeItemStack(NamespacedId.parse(item), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack palette(String item, int variant, long count) {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + item), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
