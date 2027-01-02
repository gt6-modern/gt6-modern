// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemAllocation;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B02NanofabComponentRecipesTest {
    private final UniversalRecipeIndex index = new UniversalRecipeIndex(B02AdvancedManufacturingRecipes.all());

    @Test
    void exactCannerFillsHaveSourceCostsAndSeparateOutputs() {
        var gases = List.of("argon", "krypton", "xenon", "helium_neon");
        for (int i = 0; i < gases.size(); i++) {
            var gas = gases.get(i);
            var fluid = new FluidVolume(FluidId.gt6Modern(gas), 1000);
            var match = index.findMachineDriven(StarterRecipeMaps.CANNER, 0,
                List.of(item(11000)), List.of(fluid), 16).orElseThrow();
            var recipe = match.recipe();
            assertEquals("gt6modern:b02/advanced/source_%04d/%s_laser".formatted(398 + i,
                gas), recipe.id().toString());
            assertEquals(item(11003 + i).itemId(), recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(List.of(1L), match.itemAllocations().stream().map(RecipeItemAllocation::consumedCount).toList());
            assertEquals(List.of(fluid), recipe.fluidInputs());
            assertEquals(128L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, List.of(item(11000)),
                List.of(new FluidVolume(fluid.fluidId(), 999)), 16).isEmpty());
        }
        assertTrue(index.findMachineDriven(StarterRecipeMaps.CANNER, 0, List.of(item(11000)),
            List.of(new FluidVolume(FluidId.gt6Modern("water"), 1000)), 16).isEmpty());
    }

    @Test
    void sapphirePressRequiresBothInputsWithoutReplacingRuby() {
        var match = index.findMachineDriven(StarterRecipeMaps.PRESS, 0, List.of(item(30500), item(30404)),
            List.of(), 16).orElseThrow();
        assertEquals("gt6modern:b02/advanced/source_0770/sapphire_processor", match.recipe().id().toString());
        assertEquals(item(30504).itemId(), match.recipe().itemOutputs().getFirst().itemId());
        assertEquals(1, match.recipe().itemOutputs().getFirst().itemCount());
        assertEquals(List.of(1L, 1L), match.itemAllocations().stream().map(RecipeItemAllocation::consumedCount).toList());
        assertEquals(16L, match.recipe().durationTicks());
        assertEquals(16L, match.recipe().energy().unitsPerTick());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, match.recipe().energy().energyType());
        assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0, List.of(item(30404)), List.of(), 16).isEmpty());
        assertEquals(item(30502).itemId(), index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
            List.of(item(30500), item(30402)), List.of(), 16).orElseThrow().recipe().itemOutputs().getFirst().itemId());
    }

    @Test
    void diamondAndEmeraldPressMatchOnlyTheirDistinctCrystalCircuits() {
        var suffixes = List.of("diamond", "ruby", "emerald", "sapphire");
        for (int offset : List.of(0, 2)) {
            int source = 767 + offset;
            var socket = item(30500);
            var circuit = item(30401 + offset);
            var match = index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
                List.of(socket, circuit), List.of(), 16).orElseThrow();
            assertEquals("gt6modern:b02/advanced/source_%04d/%s_processor".formatted(source, suffixes.get(offset)),
                match.recipe().id().toString());
            assertEquals(item(30501 + offset).itemId(), match.recipe().itemOutputs().getFirst().itemId());
            assertEquals(1, match.recipe().itemOutputs().getFirst().itemCount());
            assertEquals(List.of(1L, 1L), match.itemAllocations().stream().map(RecipeItemAllocation::consumedCount).toList());
            assertEquals(16L, match.recipe().durationTicks());
            assertEquals(16L, match.recipe().energy().unitsPerTick());
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, match.recipe().energy().energyType());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
                List.of(circuit), List.of(), 16).isEmpty());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
                List.of(socket), List.of(), 16).isEmpty());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
                List.of(socket, circuit), List.of(), 15).isEmpty());
        }
    }

    private static RecipeItemStack item(int meta) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + meta),
            1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
