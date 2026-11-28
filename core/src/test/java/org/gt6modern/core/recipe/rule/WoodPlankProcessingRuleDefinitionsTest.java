// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/**
 * #442: {@code WoodPlankProcessingRuleDefinitions} builds the Woods209-272 machine rules and was
 * reachable only through a GameTest. The rules are a pure table, so their shape — how many
 * recipes exist per plank, which planks get a lathe recipe at all, which saw fluids are used
 * and at what duration — can be asserted directly.
 */
class WoodPlankProcessingRuleDefinitionsTest {
    /**
     * Six vanilla planks plus seventeen internal families emitted twice (plain and fireproof)
     * is 40 plank identities. Two of them (the Compressed family) carry no stick kind and so get
     * no lathe recipe; every plank gets one injector recipe and five sawing recipes.
     */
    private static final int PLANKS = 40;
    private static final int LATHE = PLANKS - 2;
    private static final int SAWING = PLANKS * 5;

    private static List<UniversalProcessingRecipe> recipes() {
        return WoodPlankProcessingRuleDefinitions.all();
    }

    @Test
    void theTableIsDeterministicAndIdsAreUnique() {
        List<String> first = ids(recipes());
        List<String> second = ids(recipes());
        assertEquals(first, second, "the table must be stable across calls");
        assertEquals(first.size(), Set.copyOf(first).size(), "recipe ids must be unique");
        assertEquals(PLANKS + LATHE + SAWING, first.size(),
            "one injector per plank, a lathe per plank with sticks, five sawings per plank");
    }

    @Test
    void everyPlankGetsExactlyOneInjectorRecipe() {
        var injector = byMap(recipes(), StarterRecipeMaps.INJECTOR);
        assertEquals(PLANKS, injector.size());
        for (var recipe : injector) {
            // The injector consumes nine planks and yields four petrified wood.
            assertEquals(9L, recipe.itemInputs().getFirst().itemCount(),
                "injector consumes nine planks: " + recipe.id());
            assertEquals(4L, recipe.itemOutputs().getFirst().itemCount(),
                "injector yields four petrified wood: " + recipe.id());
            assertEquals(1, recipe.fluidInputs().size(), "one fluid input: " + recipe.id());
            assertEquals(1000L, recipe.fluidInputs().getFirst().amountMb(),
                "one bucket of mineral water: " + recipe.id());
        }
    }

    @Test
    void onlyPlanksWithAStickKindGetALatheRecipe() {
        var lathe = byMap(recipes(), StarterRecipeMaps.LATHE);
        assertEquals(LATHE, lathe.size());
        for (var recipe : lathe) {
            assertEquals(2L, recipe.itemOutputs().getFirst().itemCount(),
                "lathe yields two sticks: " + recipe.id());
        }
        // The Compressed family has no stick form, so variant 8 of the planks family must not
        // carry a lathe rule in either the plain or the fireproof identity.
        assertFalse(lathe.stream().anyMatch(recipe -> recipe.id().value().path().contains("/variant_8/")),
            "the no-stick plank must not have a lathe recipe");
    }

    @Test
    void everyPlankIsSawableWithTheFiveLegacyCoolants() {
        var cutter = byMap(recipes(), StarterRecipeMaps.CUTTER);
        assertEquals(SAWING, cutter.size());
        for (var recipe : cutter) {
            assertEquals(2L, recipe.itemOutputs().getFirst().itemCount(),
                "sawing yields two slabs: " + recipe.id());
            assertEquals(1, recipe.fluidInputs().size(), "one coolant per sawing rule: " + recipe.id());
        }

        // Duration and volume are per coolant, not per plank: the table reuses one triple.
        record Coolant(long millibuckets, long ticks) {}
        var expected = new java.util.HashMap<String, Coolant>();
        expected.put("water", new Coolant(12, 288));
        expected.put("spectral_dew", new Coolant(12, 288));
        expected.put("potion_mineralwater", new Coolant(12, 288));
        expected.put("distilled_water", new Coolant(9, 216));
        expected.put("lubricant", new Coolant(3, 72));

        for (var recipe : cutter) {
            String coolant = recipe.id().value().path();
            String kind = expected.keySet().stream()
                .filter(name -> coolant.endsWith("sawing_" + name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("unknown saw coolant in " + coolant));
            Coolant want = expected.get(kind);
            assertEquals(want.millibuckets(),
                recipe.fluidInputs().getFirst().amountMb(), "volume for " + coolant);
            assertEquals(want.ticks(), recipe.durationTicks(), "duration for " + coolant);
        }
    }

    @Test
    void everyRuleIsAnElectricCraftingLineRule() {
        for (var recipe : recipes()) {
            assertEquals(1, recipe.itemInputs().size(), "single item input: " + recipe.id());
            assertEquals(16L, recipe.energy().unitsPerTick(), "16 EU/t per rule: " + recipe.id());
            assertTrue(recipe.itemOutputs().size() >= 1, "every rule produces something: " + recipe.id());
        }
    }

    private static List<String> ids(List<UniversalProcessingRecipe> recipes) {
        return recipes.stream().map(recipe -> recipe.id().value().toString()).toList();
    }

    private static List<UniversalProcessingRecipe> byMap(
        List<UniversalProcessingRecipe> recipes, RecipeMapId map) {
        return recipes.stream()
            .filter(recipe -> recipe.recipeMapId().equals(map))
            .collect(Collectors.toList());
    }
}
