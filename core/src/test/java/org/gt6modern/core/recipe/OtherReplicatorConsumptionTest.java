// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.OtherReplicatorRuleDefinitions;
import org.junit.jupiter.api.Test;

class OtherReplicatorConsumptionTest {
    @Test
    void onlySevenCatalogBackedRowsAreActiveWhileOptionalModRowsStayExplicit() {
        var recipes = OtherReplicatorRuleDefinitions.all();
        assertEquals(7, recipes.size());
        assertEquals(Set.of(912, 934, 935, 936, 937, 938, 939),
            OtherReplicatorRuleDefinitions.unavailableOptionalSourceLines());
        assertTrue(recipes.stream().allMatch(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.REPLICATOR)
            && recipe.itemInputs().isEmpty() && recipe.itemOutputs().size() == 1
            && recipe.fluidInputs().size() == 1 && recipe.fluidOutputs().isEmpty()
            && recipe.energy().equals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16))
            && recipe.specialValue() == 0 && recipe.flags().equals(new RecipeFlags(false, true, true))));
    }

    @Test
    void nativeEnderPearlAndRedstoneGradesRetainAmountsSelectorsAndDurations() {
        var pearl = recipe(929);
        assertEquals("minecraft:ender_pearl", pearl.itemOutputs().getFirst().itemId().toString());
        assertEquals("gt6modern:molten_ender_pearl", pearl.fluidInputs().getFirst().fluidId().toString());
        assertEquals(1_000, pearl.fluidInputs().getFirst().amountMb());
        assertEquals(144, pearl.durationTicks());
        assertEquals(0, pearl.selector());

        long[] amounts = {250, 500, 1_000, 2_000, 4_000, 8_000};
        long[] durations = {18, 36, 72, 144, 288, 576};
        for (int index = 0; index < 6; index++) {
            var recipe = recipe(941 + index);
            assertEquals("gt6modern:molten_redstone", recipe.fluidInputs().getFirst().fluidId().toString());
            assertEquals(amounts[index], recipe.fluidInputs().getFirst().amountMb());
            assertEquals(durations[index], recipe.durationTicks());
            assertEquals(index, recipe.selector());
        }
    }

    private static UniversalProcessingRecipe recipe(int line) {
        String suffix = "source_%04d".formatted(line);
        return OtherReplicatorRuleDefinitions.all().stream()
            .filter(value -> value.id().toString().endsWith(suffix)).findFirst().orElseThrow();
    }
}
