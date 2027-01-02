// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.B03PortablePowerCellRecipes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B03PortablePowerCellRecipesTest {
    private static final long GAS_MB = 200_000L;
    private static final String H_EMPTY = "gt6modern:machine/battery_box/14700";
    private static final String H_ACTIVE = "gt6modern:machine/battery_box/14701";
    private static final String HE_EMPTY = "gt6modern:machine/multiblock_processor/14600";
    private static final String HE_ACTIVE = "gt6modern:machine/multiblock_processor/14601";

    @Test void exactTwoLegacySourcesAndPaidConsumption() {
        var recipes = B03PortablePowerCellRecipes.all();
        assertEquals(2, recipes.size());
        checkSource(recipes.get(0), "source_1096/hydrogen", H_EMPTY, H_ACTIVE, "hydrogen");
        checkSource(recipes.get(1), "source_1100/helium_3", HE_EMPTY, HE_ACTIVE, "helium_3");
    }

    @Test void liveIndexRequiresTheCorrectEmptyCellGasAmountAndEnergyRate() {
        var index = new UniversalRecipeIndex(B03PortablePowerCellRecipes.all());
        for (var empty : List.of(H_EMPTY, HE_EMPTY)) {
            var actualGas = empty.equals(H_EMPTY) ? "hydrogen" : "helium_3";
            var wrongGas = empty.equals(H_EMPTY) ? "helium_3" : "hydrogen";
            var active = empty.equals(H_EMPTY) ? H_ACTIVE : HE_ACTIVE;
            var inputs = List.of(item(empty));
            assertTrue(index.containsInput(StarterRecipeMaps.CANNER, item(empty)));
            assertFalse(index.containsInput(StarterRecipeMaps.CANNER, item(active)));
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, inputs,
                List.of(gas(actualGas, GAS_MB)), 16).isPresent());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, inputs,
                List.of(gas(actualGas, GAS_MB - 1)), 16).isEmpty());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, inputs,
                List.of(gas(wrongGas, GAS_MB)), 16).isEmpty());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, List.of(item(active)),
                List.of(gas(actualGas, GAS_MB)), 16).isEmpty());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, inputs,
                List.of(gas(actualGas, GAS_MB)), 15).isEmpty());
        }
    }

    private static void checkSource(UniversalProcessingRecipe recipe, String source, String empty,
            String active, String gasName) {
        assertEquals(RecipeId.gt6Modern("b03/portable_power_cell/" + source), recipe.id());
        assertEquals(StarterRecipeMaps.CANNER, recipe.recipeMapId());
        assertEquals(List.of(new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse(empty), Map.of()), 1)), recipe.itemInputs());
        assertEquals(List.of(item(active)), recipe.itemOutputs());
        assertEquals(List.of(gas(gasName, GAS_MB)), recipe.fluidInputs());
        assertTrue(recipe.fluidOutputs().isEmpty());
        assertEquals(256, recipe.durationTicks());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), recipe.energy());
        assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags());
        var match = UniversalRecipeMatcher.match(recipe, List.of(item(empty)),
            List.of(gas(gasName, GAS_MB + 1))).orElseThrow();
        assertEquals(1, match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertEquals(List.of(gas(gasName, GAS_MB)), match.consumedFluids());
    }

    private static RecipeItemStack item(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static FluidVolume gas(String name, long amount) {
        return new FluidVolume(FluidId.gt6Modern(name), amount);
    }
}
