// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class StoneLayerOreHostsTest {
    @Test
    void actualDolomiteBoneSelectionPlacesTheLimestoneOreCarrier() {
        var layer = OverworldStoneLayers.layers().stream()
            .filter(value -> value.layerId().equals("limestone_sedimentary_5")).findFirst().orElseThrow();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        var placed = new ArrayList<String>();
        var choice = StoneLayerOreSelector.selectWindow(false, window, layer.inlineSites(),
            -20, group -> true, new Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> {
                if (!material.toString().equals("gt6modern:bone")) return false;
                return StoneLayerOreHosts.resolve(window[3], false, material, small)
                    .map(id -> { placed.add(id.toString()); return true; }).orElse(false);
            });
        assertTrue(choice.isPresent(), "A live source Bone site must have a layer-owned carrier");
        assertEquals(List.of("gt6modern:stone_layer_limestone__bone_ore"), placed);
    }

    @Test
    void physicalHostRatherThanChalkSemanticOwnsTheDeepSmallCarrier() {
        var layer = OverworldStoneLayers.layers().get(50);
        var asbestos = org.gt6modern.core.material.MaterialId.parse("gt6modern:asbestos");
        assertEquals("gt6modern:stone_layer_deepslate_marble__asbestos_small_ore",
            StoneLayerOreHosts.resolve(StoneLayerWindow.rolling(layer, 40), true,
                asbestos, true).map(Object::toString).orElse("missing"));
    }
}
