// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/** Pure legacy break-count rule for a surface rock. */
public final class SurfaceRockHarvest {
    private SurfaceRockHarvest() {
    }

    public static int breakDropCount(int fortuneLevel, int randomRoll) {
        if (fortuneLevel < 0) {
            throw new IllegalArgumentException("Fortune level must not be negative");
        }
        if (randomRoll < 0 || randomRoll > fortuneLevel) {
            throw new IllegalArgumentException(
                "Surface-rock drop roll must be between zero and Fortune"
            );
        }
        return Math.addExact(1, randomRoll);
    }
}
