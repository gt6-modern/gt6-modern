// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Base08FluidContainer's 600-tick warm-biome rain quantum. */
public final class FluidContainerRainPolicy {
    private FluidContainerRainPolicy() { }
    public static int amount(long tick, boolean raining, boolean exposed, float temperature,
                             float downfall, boolean thunder) {
        if (tick % 600 != 10 || !raining || !exposed || temperature < 0.2F || downfall <= 0) return 0;
        return (int) Math.max(1, downfall * 100) * (thunder ? 2 : 1);
    }
}
