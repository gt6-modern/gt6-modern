// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.Arrays;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.junit.jupiter.api.Test;

class StoneLayerMutationOutcomeTest {
    @Test
    void oreOnlyMutationCountsAsFeatureWork() {
        var layer = OverworldStoneLayers.layers().get(32);
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        var outcome = StoneLayerBlockOrchestrator.placeWindow(layer, window, 0, 40, 0,
            bound -> 1, (x, y, z) -> RandomSmallGemOres.EMERALD,
            () -> true, material -> false, () -> false);
        assertTrue(outcome.changed(), "Successful ore placement must count in Feature.place's result");
        assertFalse(StoneLayerBlockOrchestrator.Outcome.UNCHANGED.changed());
    }
}
