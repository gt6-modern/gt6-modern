// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FluidContainerRainPolicy} (zero test references): Base08FluidContainer's
 * 600-tick warm-biome rain quantum. */
class FluidContainerRainPolicyTest {
    private static int amount(long tick, boolean raining, boolean exposed, float temperature,
            float downfall, boolean thunder) {
        return FluidContainerRainPolicy.amount(tick, raining, exposed, temperature, downfall, thunder);
    }

    @Test
    void qualifyingRainFillsByDownfallHundredthsAndDoublesOnThunder() {
        assertEquals(25, amount(10, true, true, 0.5F, 0.25F, false));
        assertEquals(50, amount(10, true, true, 0.5F, 0.25F, true));
        assertEquals(15, amount(610, true, true, 0.5F, 0.15F, false));
        assertEquals(20, amount(1210, true, true, 0.5F, 0.2F, false));
        assertEquals(25, amount(10, true, true, 0.5F, 0.259F, false),
            "legacy truncates the hundredths, it does not round: 25.9 -> 25");
        assertEquals(50, amount(10, true, true, 0.5F, 0.259F, true),
            "legacy truncates before doubling: 25 * 2 = 50, not round-then-double 52");
    }

    @Test
    void tinyOrTraceDownfallStillYieldsAtLeastOne() {
        assertEquals(1, amount(10, true, true, 0.5F, 0.001F, false));
        assertEquals(2, amount(10, true, true, 0.5F, 0.001F, true));
    }

    @Test
    void onlyTheTenModuloSixHundredTickQualifies() {
        assertEquals(0, amount(0, true, true, 0.5F, 0.5F, false));
        assertEquals(0, amount(11, true, true, 0.5F, 0.5F, false));
        assertEquals(0, amount(609, true, true, 0.5F, 0.5F, false));
    }

    @Test
    void everyGateFailsClosedToZero() {
        assertEquals(0, amount(10, false, true, 0.5F, 0.5F, false), "not raining");
        assertEquals(0, amount(10, true, false, 0.5F, 0.5F, false), "not exposed");
        assertEquals(0, amount(10, true, true, 0.19F, 0.5F, false), "too cold");
        assertEquals(0, amount(10, true, true, Math.nextDown(0.2F), 0.5F, false),
            "the legacy predicate is temperature >= 0.2F, so just below it must fail");
        assertEquals(1, amount(10, true, true, 0.2F, 0.01F, false),
            "exactly 0.2F is the inclusive boundary and must qualify");
        assertEquals(0, amount(10, true, true, 0.5F, 0.0F, false), "no downfall");
        assertEquals(0, amount(10, true, true, 0.5F, -0.1F, false), "negative downfall");
    }
}
