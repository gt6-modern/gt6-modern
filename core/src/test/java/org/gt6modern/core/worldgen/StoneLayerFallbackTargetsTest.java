// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class StoneLayerFallbackTargetsTest {
    @Test
    void chalkCobbleAndMossyUseTheMarbleHostForms() {
        var chalk = OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.material().toString().equals("gt6modern:chalk"))
            .findFirst().orElseThrow();
        var slot = StoneLayerWindow.rolling(chalk, 40);
        assertEquals(NamespacedId.parse("gt6modern:cobble_marble"),
            StoneLayerFallbackTargets.target(slot, false, StoneLayerFallbackTargets.Kind.COBBLE));
        assertEquals(NamespacedId.parse("gt6modern:mossy_marble"),
            StoneLayerFallbackTargets.target(slot, false, StoneLayerFallbackTargets.Kind.MOSSY));
    }

    @Test
    void absentOptionalHostRetainsVanillaCobble() {
        var chert = OverworldStoneLayers.layers().get(10);
        assertEquals(NamespacedId.parse("minecraft:mossy_cobblestone"),
            StoneLayerFallbackTargets.target(StoneLayerWindow.rolling(chert, 40), false,
                StoneLayerFallbackTargets.Kind.MOSSY));
    }

    @Test
    void noDeepSentinelUsesTheSourceSlateCobbleCarrier() {
        var sulfur = OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals("granite_sulfur")).findFirst().orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:cobble_slate"),
            StoneLayerFallbackTargets.target(StoneLayerWindow.initial(sulfur), false,
                StoneLayerFallbackTargets.Kind.COBBLE));
    }
}
