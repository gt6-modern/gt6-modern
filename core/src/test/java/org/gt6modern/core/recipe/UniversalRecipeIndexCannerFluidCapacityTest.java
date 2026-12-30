// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class UniversalRecipeIndexCannerFluidCapacityTest {
    private static final RecipeMapId CANNER = RecipeMapId.gt6Modern("canner");
    private static final RecipeMapId OTHER = RecipeMapId.gt6Modern("bath");
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");

    @Test void maximumIndividualSameFluidInputIsMapWideNotSumOrOutputOrSelectedRecipe() {
        var first = recipe("first", CANNER, 0, 16,
            List.of(new FluidVolume(WATER, 500), new FluidVolume(WATER, 600)), 5000);
        var second = recipe("second", CANNER, 2, 8192,
            List.of(new FluidVolume(WATER, 900), new FluidVolume(LAVA, 75)), 7000);
        var foreign = recipe("foreign", OTHER, 0, 16,
            List.of(new FluidVolume(WATER, 9000)), 15000);
        var index = new UniversalRecipeIndex(List.of(first, second, foreign));

        assertEquals(900, index.maxIndividualFluidInputAmount(CANNER, WATER));
        assertEquals(75, index.maxIndividualFluidInputAmount(CANNER, LAVA));
        assertEquals(9000, index.maxIndividualFluidInputAmount(OTHER, WATER));
        assertEquals(0, index.maxIndividualFluidInputAmount(OTHER, LAVA));
        assertEquals(0, index.maxIndividualFluidInputAmount(RecipeMapId.gt6Modern("missing"), WATER));
        assertEquals(0, new UniversalRecipeIndex(List.of()).maxIndividualFluidInputAmount(CANNER, WATER));
        assertEquals(first, index.findMachineDriven(CANNER, 0, List.of(),
            List.of(new FluidVolume(WATER, 1100)), 16).orElseThrow().recipe());
        // Capacity is map metadata, not an altered recipe match or a mutated index.
        assertEquals(900, index.maxIndividualFluidInputAmount(CANNER, WATER));
        assertTrue(index.findMachineDriven(CANNER, 2, List.of(),
            List.of(new FluidVolume(WATER, 900), new FluidVolume(LAVA,75)), 16).isEmpty());
    }

    private static UniversalProcessingRecipe recipe(String id, RecipeMapId map, int selector, long rate,
                                                     List<FluidVolume> inputs, long output) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("test/canner_fluid_capacity/" + id),
            map, List.of(), List.of(), List.of(), inputs, List.of(new FluidVolume(WATER, output)),
            1, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, rate), 0,
            RecipeFlags.LEGACY_DEFAULTS, selector);
    }
}
