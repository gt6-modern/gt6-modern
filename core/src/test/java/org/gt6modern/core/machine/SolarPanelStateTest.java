// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class SolarPanelStateTest {
    private static final SolarPanelEnvironment CLEAR_DAY = new SolarPanelEnvironment(true, false, false, true, false, true);

    @Test void literalWeatherAndDaylightMatrixIncludesBothOutputTiers() {
        assertEquals(8, SolarPanelState.generated(CLEAR_DAY, true, 8));
        assertEquals(16, SolarPanelState.generated(CLEAR_DAY, true, 16));
        assertEquals(0, SolarPanelState.generated(new SolarPanelEnvironment(true, true, false, true, false, true), true, 16));
        assertEquals(0, SolarPanelState.generated(new SolarPanelEnvironment(true, true, true, true, false, true), true, 16));
        assertEquals(8, SolarPanelState.generated(new SolarPanelEnvironment(true, false, true, false, true, true), true, 16));
        assertEquals(2, SolarPanelState.generated(new SolarPanelEnvironment(true, false, false, true, true, true), true, 16));
        assertEquals(16, SolarPanelState.generated(new SolarPanelEnvironment(true, false, false, true, true, false), true, 16));
        assertEquals(2, SolarPanelState.generated(new SolarPanelEnvironment(true, false, false, false, false, true), true, 16));
        assertEquals(0, SolarPanelState.generated(new SolarPanelEnvironment(true, false, false, false, true, true), true, 16));
        assertEquals(2, SolarPanelState.generated(new SolarPanelEnvironment(true, false, false, false, true, false), true, 16),
            "night rain in a dry biome remains the clear-night 1/8 branch");
    }

    @Test void cachedSkyOnlyChangesOnExplicitRefresh() {
        SolarPanelState panel = new SolarPanelState(8);
        panel.tick(CLEAR_DAY, true, false);
        assertEquals(8, panel.snapshot().storedEnergy());
        panel.tick(new SolarPanelEnvironment(false, false, false, true, false, true), false, false);
        assertEquals(8, panel.snapshot().storedEnergy());
        panel.tick(new SolarPanelEnvironment(false, false, false, true, false, true), true, false);
        assertEquals(0, panel.snapshot().storedEnergy());
    }

    @Test void minimumIsInclusiveAndOnlySuccessfulDispatchClearsEnergy() {
        SolarPanelState panel = new SolarPanelState(8);
        panel.tick(new SolarPanelEnvironment(true, false, false, false, false, true), true, false);
        assertTrue(panel.snapshot().active(), "1 EU must meet the 8/8 minimum");
        assertEquals(1, panel.snapshot().storedEnergy());
        panel.tick(CLEAR_DAY, false, true);
        assertTrue(panel.snapshot().emittedEnergy());
        assertEquals(0, panel.snapshot().storedEnergy());
    }

    @Test void stoppedPanelRetainsStateAndRestoresIt() {
        SolarPanelState panel = new SolarPanelState(16);
        panel.tick(CLEAR_DAY, true, false);
        panel.setStopped(true);
        SolarPanelSnapshot stopped = panel.snapshot();
        panel.tick(new SolarPanelEnvironment(false, true, false, false, true, true), true, true);
        assertEquals(stopped, panel.snapshot());
        SolarPanelState restored = new SolarPanelState(panel.snapshot());
        assertTrue(restored.snapshot().stopped());
        assertFalse(restored.snapshot().emittedEnergy());
    }

    @Test void resumingInvalidatesCachedSkyImmediately() {
        SolarPanelState panel = new SolarPanelState(8);
        panel.tick(CLEAR_DAY, true, false);
        panel.setStopped(true);
        panel.setStopped(false);
        assertFalse(panel.snapshot().skyKnown());
        panel.tick(new SolarPanelEnvironment(false, false, false, true, false, true), false, false);
        assertEquals(0, panel.snapshot().storedEnergy());
    }
}
