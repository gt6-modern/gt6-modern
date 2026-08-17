// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.core.machine.BronzeSteamEngine;

/** Presentation-only translation of stored KU into the legacy 32-color scale. */
public final class SteamEngineVisualBands {
    public static final int BAND_COUNT = 32;
    private static final int[] LEGACY_ARGB = {
        0xFF0000FF, 0xFF0011EE, 0xFF0022DD, 0xFF0033CC,
        0xFF0044BB, 0xFF0055AA, 0xFF006699, 0xFF007788,
        0xFF008877, 0xFF009966, 0xFF00AA55, 0xFF00BB44,
        0xFF00CC33, 0xFF00DD22, 0xFF00EE11, 0xFF00FF00,
        0xFF00FF00, 0xFF11EE00, 0xFF22DD00, 0xFF33CC00,
        0xFF44BB00, 0xFF55AA00, 0xFF669900, 0xFF778800,
        0xFF887700, 0xFF996600, 0xFFAA5500, 0xFFBB4400,
        0xFFCC3300, 0xFFDD2200, 0xFFEE1100, 0xFFFF0000
    };

    private SteamEngineVisualBands() {
    }

    public static int fromStoredKineticUnits(long storedKineticUnits) {
        if (storedKineticUnits < 0
            || storedKineticUnits > BronzeSteamEngine.KINETIC_CAPACITY) {
            throw new IllegalArgumentException(
                "Stored KU outside Bronze Steam Engine capacity: " + storedKineticUnits
            );
        }
        return (int) Math.min(
            BAND_COUNT - 1,
            storedKineticUnits * BAND_COUNT / BronzeSteamEngine.KINETIC_CAPACITY
        );
    }

    public static int argb(int band) {
        if (band < 0 || band >= BAND_COUNT) {
            throw new IllegalArgumentException("Invalid Steam Engine visual band: " + band);
        }
        return LEGACY_ARGB[band];
    }
}
