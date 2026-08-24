// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127G task 9 (D096): the seven Overworld fluid-spring registrations
 * locked verbatim to Loader_Worldgen.java L782-L788.
 */
class OverworldFluidSpringsTest {

    @Test
    void springsLockLegacyRegistrationOrderAndValues() {
        assertEquals(7, OverworldFluidSprings.springs().size());
        // Loader_Worldgen.java L782-L788, registration order:
        // extraheavy/heavy/medium/light oils at 1/400 with indicator 2,
        // natural gas at 1/200 with indicator 1, geothermal water at 1/100
        // with indicator 3, lava at 1/200 with indicator 1
        // [fix-round I-1: the legacy L788 constructor's 6th argument is 1,
        // not 0].
        var springs = OverworldFluidSprings.springs();
        assertSpring(springs.get(0), "overworld.fluid.oil.extraheavy", 400,
            "gt6modern:liquid_extra_heavy_oil", 6000, 2);
        assertSpring(springs.get(1), "overworld.fluid.oil.heavy", 400,
            "gt6modern:liquid_heavy_oil", 6000, 2);
        assertSpring(springs.get(2), "overworld.fluid.oil.medium", 400,
            "gt6modern:liquid_medium_oil", 6000, 2);
        assertSpring(springs.get(3), "overworld.fluid.oil.light", 400,
            "gt6modern:liquid_light_oil", 6000, 2);
        assertSpring(springs.get(4), "overworld.fluid.gas.natural", 200,
            "gt6modern:gas_natural_gas", 3000, 1);
        assertSpring(springs.get(5), "overworld.fluid.water", 100,
            "gt6modern:watergeothermal", 500, 3);
        assertSpring(springs.get(6), "overworld.fluid.lava", 200,
            "minecraft:lava", 1000, 1);

        Set<String> ids = new HashSet<>();
        for (FluidSpringDefinition spring : springs) {
            assertTrue(ids.add(spring.springId()));
            // The body block identity is the fluid's own source block.
            assertEquals(spring.bodyFluid().value(), spring.bodyBlock());
            assertTrue(spring.hasSpringFluid());
        }
        // Every spring carries an indicator type (lava's is 1, fix-round
        // I-1); the indicator surface itself is deferred (D096).
        assertTrue(springs.get(6).hasIndicator());
        assertTrue(springs.get(5).hasIndicator());
    }

    @Test
    void springFluidIdentitiesResolveThroughTheT127CNames() {
        // The oil family keeps the catalog's modern ids (legacy-name
        // resolution precedent: legacy Oil_ExtraHeavy -> heavyoil ->
        // gt6modern:liquid_extra_heavy_oil).
        for (FluidSpringDefinition spring : OverworldFluidSprings.springs()) {
            switch (spring.springId()) {
                case "overworld.fluid.lava" ->
                    assertEquals("minecraft:lava", spring.bodyFluid().toString());
                default ->
                    assertTrue(spring.bodyFluid().toString().startsWith("gt6modern:"));
            }
        }
    }

    private static void assertSpring(
        FluidSpringDefinition spring,
        String springId,
        int probability,
        String bodyFluid,
        long amountMb,
        int indicatorType
    ) {
        assertEquals(springId, spring.springId());
        assertEquals(probability, spring.probability());
        assertEquals(bodyFluid, spring.bodyFluid().toString());
        assertEquals(amountMb, spring.springFluidAmountMb());
        assertEquals(indicatorType, spring.indicatorType());
    }
}
