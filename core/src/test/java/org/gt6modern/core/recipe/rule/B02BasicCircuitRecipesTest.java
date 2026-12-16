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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B02BasicCircuitRecipesTest {
    private final UniversalRecipeIndex index = new UniversalRecipeIndex(B02BasicCircuitRecipes.all());

    @Test
    void pressConsumesExactPlateWiringAndFourBasicParts() {
        var plate = index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
            List.of(item(30000, 1), item(30001, 1)), List.of(), 16).orElseThrow();
        assertEquals(itemId(30002), plate.recipe().itemOutputs().getFirst().itemId());
        assertEquals(List.of(1L, 1L), plate.itemAllocations().stream()
            .map(org.gt6modern.core.recipe.RecipeItemAllocation::consumedCount).toList());
        var board = index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
            List.of(item(30002, 1), item(30101, 4)), List.of(), 16).orElseThrow();
        assertEquals(itemId(30201), board.recipe().itemOutputs().getFirst().itemId());
        assertEquals(List.of(1L, 4L), board.itemAllocations().stream()
            .map(org.gt6modern.core.recipe.RecipeItemAllocation::consumedCount).toList());
        for (var match : List.of(plate, board)) {
            assertEquals(1L, match.recipe().itemOutputs().getFirst().itemCount());
            assertEquals(64L, match.recipe().durationTicks());
            assertEquals(16L, match.recipe().energy().unitsPerTick());
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, match.recipe().energy().energyType());
        }
        assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0,
            List.of(item(30002, 1), item(30101, 3)), List.of(), 16).isEmpty());
    }

    @Test
    void eachSourceSolderTakesExactlyHalfAUnitAndNoEnergy() {
        for (String name : List.of("molten_lead", "molten_tin", "molten_soldering_alloy")) {
            var fluid = FluidId.gt6Modern(name);
            var match = index.findMachineDriven(StarterRecipeMaps.BATH, 0, List.of(item(30201, 1)),
                List.of(new FluidVolume(fluid, 73)), 0).orElseThrow();
            assertEquals(List.of(new FluidVolume(fluid, 72)), match.recipe().fluidInputs());
            assertEquals(itemId(30301), match.recipe().itemOutputs().getFirst().itemId());
            assertEquals(1L, match.recipe().itemOutputs().getFirst().itemCount());
            assertEquals(1L, match.itemAllocations().getFirst().consumedCount());
            assertEquals(0L, match.recipe().energy().unitsPerTick());
            assertEquals(64L, match.recipe().durationTicks());
            assertTrue(index.findMachineDriven(StarterRecipeMaps.BATH, 0, List.of(item(30201, 1)),
                List.of(new FluidVolume(fluid, 71)), 0).isEmpty());
        }
        assertTrue(index.findMachineDriven(StarterRecipeMaps.BATH, 0, List.of(item(30201, 1)),
            List.of(new FluidVolume(FluidId.gt6Modern("molten_copper"), 72)), 0).isEmpty());
    }

    @Test
    void redstoneAlloyBasicPartsKeepSingleAndBatchCosts() {
        for (int count : List.of(1, 9)) {
            String dust = count == 1 ? "dust_tiny" : "dust";
            var match = index.findMachineDriven(StarterRecipeMaps.PRESS, 0, List.of(
                form("copper", "wire_fine", count), form("redstone", dust, 1),
                form("redstone_alloy", "plate_gem_tiny", count)), List.of(), 16).orElseThrow();
            assertEquals(List.of((long) count, 1L, (long) count), match.itemAllocations().stream()
                .map(org.gt6modern.core.recipe.RecipeItemAllocation::consumedCount).toList());
            assertEquals(itemId(30101), match.recipe().itemOutputs().getFirst().itemId());
            assertEquals((long) count, match.recipe().itemOutputs().getFirst().itemCount());
            assertEquals(16L, match.recipe().durationTicks());
            assertEquals(16L, match.recipe().energy().unitsPerTick());
        }
        assertTrue(index.findMachineDriven(StarterRecipeMaps.PRESS, 0, List.of(
            form("copper", "wire_fine", 1), form("redstone", "dust_tiny", 1),
            form("redstone_alloy", "plate_gem", 1)), List.of(), 16).isEmpty());
    }

    private static RecipeItemStack form(String material, String form, int count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static RecipeItemStack item(int meta, int count) {
        return new RecipeItemStack(itemId(meta), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static NamespacedId itemId(int meta) {
        return NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + meta);
    }
}
