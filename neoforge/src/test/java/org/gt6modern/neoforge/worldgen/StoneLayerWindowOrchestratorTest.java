// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.junit.jupiter.api.Test;

class StoneLayerWindowOrchestratorTest {
    @Test
    void actualBlockOrchestratorAttemptsRandomGemBetweenDistinctBasaltShares() {
        var basalt = OverworldStoneLayers.layers().get(32);
        var otherBasalt = OverworldStoneLayers.layers().get(33);
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(basalt, 40));
        window[4] = StoneLayerWindow.rolling(otherBasalt, 41);
        var placed = new ArrayList<String>();
        var outcome = StoneLayerBlockOrchestrator.placeWindow(basalt, window,
            0, 40, 0, bound -> 0, (x, y, z) -> RandomSmallGemOres.EMERALD,
            () -> false, material -> { placed.add(material.toString()); return true; },
            () -> { placed.add("incorrect_stone_fallback"); return true; });
        assertEquals(StoneLayerBlockOrchestrator.Outcome.ORE_PLACED, outcome);
        assertEquals(List.of("gt6modern:emerald"), placed);
    }
}
