// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

/**
 * Issue #724: the redstone-crystal cutter fixture asks for "water". Vanilla water is not a row of
 * the GT6 fluid catalog, so resolving it through the legacy-name index threw
 * {@code NoSuchElementException} inside a GameTest sequence and crashed the whole test server.
 */
class B02AdvancedManufacturingFluidFixtureTest {
    @Test
    void waterResolvesToTheVanillaFluidThatTheCutterRuleUses() {
        FluidVolume water = B02AdvancedManufacturingGameTests.fluid("water", 192);
        assertEquals("minecraft:water", water.fluidId().toString());
        assertEquals(192, water.amountMb());
    }

    @Test
    void catalogLegacyNamesStillResolveThroughTheIndex() {
        FluidVolume helium = B02AdvancedManufacturingGameTests.fluid("helium", 1000);
        assertEquals("gt6modern:helium", helium.fluidId().toString());
        assertEquals(1000, helium.amountMb());
    }
}
