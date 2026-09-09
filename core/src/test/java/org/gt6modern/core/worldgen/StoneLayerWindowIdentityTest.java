// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class StoneLayerWindowIdentityTest {
    @Test
    void differentBasaltSharesSelectAnInterfaceInsteadOfTheCurrentInlineOre() {
        var layers = OverworldStoneLayers.layers();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(byId("basalt"), 40));
        window[3] = StoneLayerWindow.rolling(byId("basalt_primary"), 40);
        window[5] = StoneLayerWindow.rolling(byId("basalt_hbm"), 42);
        var placed = new java.util.ArrayList<String>();
        StoneLayerOreSelector.selectWindow(false, window, window[3].layer().inlineSites(),
            -40, group -> true, new java.util.Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> { placed.add(material.toString()); return true; });
        assertEquals(List.of(), placed,
            "Distinct basalt source shares are an interface with no basalt/basalt ore table");
    }

    @Test
    void distinctSameMaterialSharesOpenTheRealRandomGemFallback() {
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(byId("basalt"), 40));
        window[4] = StoneLayerWindow.rolling(byId("basalt_hbm"), 40);
        var placed = new java.util.ArrayList<String>();
        boolean result = RandomSmallGemOres.tryPlace(
            StoneLayerWindow.different(window[2], window[4]), true, 0, 40, 0,
            bound -> 0, (x, y, z) -> RandomSmallGemOres.EMERALD,
            material -> { placed.add(material.toString()); return true; });
        assertTrue(result);
        assertEquals(List.of("gt6modern:emerald"), placed);
    }

    @Test
    void independentlySubstitutedNoDeepSharesAreTheSameSentinel() {
        assertEquals(false, StoneLayerWindow.different(
            StoneLayerWindow.initial(byId("granite_sulfur")),
            StoneLayerWindow.initial(byId("granite_kno3"))));
        assertTrue(StoneLayerWindow.different(
            StoneLayerWindow.rolling(byId("granite_sulfur"), 24),
            StoneLayerWindow.rolling(byId("granite_kno3"), 24)));
    }

    private static StoneLayerDefinition byId(String id) {
        return OverworldStoneLayers.layers().stream().filter(layer -> layer.layerId().equals(id))
            .findFirst().orElseThrow();
    }
}
