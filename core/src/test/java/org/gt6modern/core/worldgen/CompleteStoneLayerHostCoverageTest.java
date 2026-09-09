// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.LinkedHashMap;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class CompleteStoneLayerHostCoverageTest {
    @Test
    void everySourceInlineSiteHasBothSizeLanesOnItsPhysicalHostPair() {
        for (var layer : OverworldStoneLayers.layers()) {
            for (var site : layer.inlineSites()) {
                if (site.explicitBlock().isPresent()) continue;
                requirePair(layer, site.material());
            }
        }
    }

    @Test
    void everyInterfaceAndRandomGemDemandResolvesAcrossAllPhysicalHosts() {
        var hosts = new LinkedHashMap<String, StoneLayerDefinition>();
        OverworldStoneLayers.layers().forEach(layer -> hosts.putIfAbsent(layer.stoneBlock().toString(), layer));
        for (var layer : hosts.values()) {
            for (var pair : StoneLayerOreTables.INTERFACE_ENTRIES) {
                for (var site : pair.sites()) requirePair(layer, site.material());
            }
            for (var material : RandomSmallGemOres.MATERIALS) {
                for (boolean deep : new boolean[] {false, true}) {
                    assertTrue(StoneLayerOreHosts.resolve(StoneLayerWindow.rolling(layer, 40),
                        deep, material, true).isPresent(), layer.layerId() + " small gem " + material);
                }
            }
            for (var site : StoneLayerOreTables.DEEPSLATE_SITES) {
                for (boolean small : new boolean[] {false, true}) {
                    assertTrue(StoneLayerOreHosts.resolve(StoneLayerWindow.rolling(layer, 40),
                        true, site.material(), small).isPresent(), layer.layerId() + " deep " + site.material());
                }
            }
        }
    }

    private static void requirePair(StoneLayerDefinition layer, MaterialId material) {
        for (boolean deep : new boolean[] {false, true}) {
            for (boolean small : new boolean[] {false, true}) {
                assertTrue(StoneLayerOreHosts.resolve(StoneLayerWindow.rolling(layer, 40),
                    deep, material, small).isPresent(),
                    layer.layerId() + " " + material + " deep=" + deep + " small=" + small);
            }
        }
    }
}
