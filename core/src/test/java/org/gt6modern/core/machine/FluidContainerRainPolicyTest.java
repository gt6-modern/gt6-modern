// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FluidContainerRainPolicy} (zero test references): Base08FluidContainer's
 * 600-tick warm-biome rain quantum. */
class FluidContainerRainPolicyTest {
    private static final long QUALIFYING_TICK = 10;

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
        assertEquals(QUALIFYING_TICK, 10);
        assertEquals(0, amount(609, true, true, 0.5F, 0.5F, false));
    }

    @Test
    void everyGateFailsClosedToZero() {
        assertEquals(0, amount(10, false, true, 0.5F, 0.5F, false), "not raining");
        assertEquals(0, amount(10, true, false, 0.5F, 0.5F, false), "not exposed");
        assertEquals(0, amount(10, true, true, 0.19F, 0.5F, false), "too cold");
        assertEquals(0, amount(10, true, true, 0.5F, 0.0F, false), "no downfall");
        assertEquals(0, amount(10, true, true, 0.5F, -0.1F, false), "negative downfall");
    }
}
