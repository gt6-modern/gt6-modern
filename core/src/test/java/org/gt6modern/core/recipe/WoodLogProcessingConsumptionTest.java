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
import org.gt6modern.core.recipe.rule.WoodLogProcessingRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class WoodLogProcessingConsumptionTest {
    private static final RecipeMapId PRESSURE_WASHER = StarterRecipeMaps.PRESSURE_WASHER;
    private static final RecipeMapId CUTTER = StarterRecipeMaps.CUTTER;
    private static final RecipeMapId LATHE = StarterRecipeMaps.LATHE;
    private static final RecipeMapId COKE_OVEN = StarterRecipeMaps.COKE_OVEN;

    @Test
    void fiftyOwnedLogsReachOnlyTheirAvailableGtMachineBranches() {
        var recipes = WoodLogProcessingRuleDefinitions.all();
        assertEquals(168, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(PRESSURE_WASHER)).count(),
            "Woods166-167 excludes eight beamless Log1 identities and RM.pressurewash expands four waters");
        assertEquals(250, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(CUTTER)).count(),
            "Woods169: 50 modern-owned logs multiplied by five source sawing fluids");
        assertEquals(42, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(LATHE)).count(),
            "Woods170: the eight Log1 identities explicitly carry no long-stick output");
        assertEquals(50, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(COKE_OVEN)).count(),
            "Woods176-180: all 50 owned logs retain their explicit charcoal and creosote outputs");
        assertFalse(recipes.stream().anyMatch(recipe -> recipe.id().toString().contains("pulver")),
            "RM.pulverizing is an external-machine compatibility helper, not an invented universal map");
    }

    @Test
    void willowLogPreservesBeamBarkPlankStickAndCokeOutputs() {
        var index = new UniversalRecipeIndex(WoodLogProcessingRuleDefinitions.all());
        var log = palette("log_a", 2, 1);

        var washWater = new FluidVolume(FluidId.parse("minecraft:water"), 200);
        var wash = index.findMachineDriven(PRESSURE_WASHER, 0, List.of(log), List.of(washWater), 16);
        assertTrue(wash.isPresent(), "Woods166-167 must preserve the WoodEntry-to-BeamEntry identity");
        assertEquals(List.of(palette("beam_a", 2, 1), form("dust", "bark", 1)),
            wash.orElseThrow().recipe().itemOutputs());
        assertEquals(64, wash.orElseThrow().recipe().durationTicks());

        var water = new FluidVolume(FluidId.parse("minecraft:water"), 16);
        var saw = index.findMachineDriven(CUTTER, 0, List.of(log), List.of(water), 16);
        assertTrue(saw.isPresent());
        assertEquals(List.of(palette("planks", 2, 6), form("dust", "bark", 1)),
            saw.orElseThrow().recipe().itemOutputs());
        assertEquals(512, saw.orElseThrow().recipe().durationTicks());

        var lathe = index.findMachineDriven(LATHE, 0, List.of(log), List.of(), 16);
        assertTrue(lathe.isPresent());
        assertEquals(List.of(form("stick_long", "willow", 4), form("dust", "willow", 1)),
            lathe.orElseThrow().recipe().itemOutputs());
        assertEquals(80, lathe.orElseThrow().recipe().durationTicks());

        var coke = index.findMachineDriven(COKE_OVEN, 0, List.of(log), List.of(), 0);
        assertTrue(coke.isPresent());
        assertEquals(List.of(exact("minecraft:charcoal", 1), exact("minecraft:charcoal", 1)),
            coke.orElseThrow().recipe().itemOutputs());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:creosote"), 500)),
            coke.orElseThrow().recipe().fluidOutputs());
        assertEquals(3600, coke.orElseThrow().recipe().durationTicks());
    }

    @Test
    void beamlessFrozenLogStillSawsAndCokesButDoesNotGainBeamOrStickBranches() {
        var recipes = WoodLogProcessingRuleDefinitions.all();
        var frozen = palette("log_1", 3, 1);
        assertTrue(recipes.stream().anyMatch(recipe -> sameInput(recipe, frozen)
            && recipe.recipeMapId().equals(CUTTER)));
        assertFalse(recipes.stream().anyMatch(recipe -> sameInput(recipe, frozen)
            && (recipe.recipeMapId().equals(PRESSURE_WASHER) || recipe.recipeMapId().equals(LATHE))));
        var coke = new UniversalRecipeIndex(recipes)
            .findMachineDriven(COKE_OVEN, 0, List.of(frozen), List.of(), 0).orElseThrow().recipe();
        assertEquals(List.of(exact("minecraft:charcoal", 1)), coke.itemOutputs());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:creosote"), 50)), coke.fluidOutputs());
    }

    @Test
    void cinnamonLogsPreferTheOwnedFoodCarrierForAllFourBarkOutputs() {
        var recipes = WoodLogProcessingRuleDefinitions.all();
        for (String family : List.of("log_b", "log_b_fireproof")) {
            for (int variant : List.of(1, 13)) {
                var input = palette(family, variant, 1);
                var saw = recipes.stream().filter(recipe -> sameInput(recipe, input)
                    && recipe.recipeMapId().equals(CUTTER)).findFirst().orElseThrow();
                assertEquals(exact("gt6modern:standalone_multi_item_food_280", 1),
                    saw.itemOutputs().get(1), family + '/' + variant);
            }
        }
    }

    private static boolean sameInput(UniversalProcessingRecipe recipe, RecipeItemStack stack) {
        if (recipe.itemInputs().isEmpty()) return false;
        return recipe.itemInputs().getFirst().selector() instanceof RecipeItemSelector.Item selector
            && selector.itemId().equals(stack.itemId()) && selector.components().equals(stack.components());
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
