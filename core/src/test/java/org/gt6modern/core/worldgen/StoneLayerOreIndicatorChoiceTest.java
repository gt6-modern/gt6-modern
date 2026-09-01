// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Locks propagation of StoneLayerOres.mGenerateIndicators through a placed choice. */
class StoneLayerOreIndicatorChoiceTest {
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");

    @Test
    void successfulChoiceCarriesTheExactSiteIndicatorFlag() {
        assertTrue(select(true).generateIndicators());
        assertFalse(select(false).generateIndicators());
    }

    private static StoneLayerOreSelector.OreChoice select(boolean indicator) {
        StoneLayerOreSite site = new StoneLayerOreSite(
            MaterialId.gt6Modern("gold"),
            1,
            -64,
            320,
            Set.of(),
            indicator
        );
        return StoneLayerOreSelector.select(
            false,
            BASALT,
            BASALT,
            BASALT,
            BASALT,
            List.of(site),
            0,
            group -> true,
            new ZeroRandom(),
            (material, small) -> true
        ).orElseThrow();
    }

    private static final class ZeroRandom extends Random {
        @Override
        public int nextInt(int bound) {
            return 0;
        }
    }
}
