// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.machine.BronzeSteamEngine;
import org.junit.jupiter.api.Test;

class SteamEngineVisualBandsTest {
    @Test
    void storedEnergyMapsToAllLegacyBandBoundaries() {
        assertEquals(0, SteamEngineVisualBands.fromStoredKineticUnits(0));
        assertEquals(0, SteamEngineVisualBands.fromStoredKineticUnits(749));
        assertEquals(1, SteamEngineVisualBands.fromStoredKineticUnits(750));
        assertEquals(15, SteamEngineVisualBands.fromStoredKineticUnits(11_999));
        assertEquals(16, SteamEngineVisualBands.fromStoredKineticUnits(12_000));
        assertEquals(31, SteamEngineVisualBands.fromStoredKineticUnits(23_250));
        assertEquals(
            31,
            SteamEngineVisualBands.fromStoredKineticUnits(
                BronzeSteamEngine.KINETIC_CAPACITY
            )
        );
    }

    @Test
    void palettePreservesBlueGreenRedLegacyEndpoints() {
        assertEquals(0xFF0000FF, SteamEngineVisualBands.argb(0));
        assertEquals(0xFF00FF00, SteamEngineVisualBands.argb(15));
        assertEquals(0xFF00FF00, SteamEngineVisualBands.argb(16));
        assertEquals(0xFFFF0000, SteamEngineVisualBands.argb(31));
    }

    @Test
    void invalidEnergyAndBandValuesFailClosed() {
        assertThrows(
            IllegalArgumentException.class,
            () -> SteamEngineVisualBands.fromStoredKineticUnits(-1)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> SteamEngineVisualBands.fromStoredKineticUnits(
                BronzeSteamEngine.KINETIC_CAPACITY + 1
            )
        );
        assertThrows(IllegalArgumentException.class, () -> SteamEngineVisualBands.argb(-1));
        assertThrows(
            IllegalArgumentException.class,
            () -> SteamEngineVisualBands.argb(SteamEngineVisualBands.BAND_COUNT)
        );
    }
}
