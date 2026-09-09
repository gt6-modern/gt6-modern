// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerOreSelector;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.junit.jupiter.api.Test;

class StoneLayerOreCarrierPlatformTest {
    @Test
    void selectedDolomiteBoneResolvesToARegisteredLimestoneBlockAndItem() {
        var layer = OverworldStoneLayers.layers().stream()
            .filter(value -> value.layerId().equals("limestone_sedimentary_5")).findFirst().orElseThrow();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        var placed = new ArrayList<String>();
        StoneLayerOreSelector.selectWindow(false, window, layer.inlineSites(), -20,
            group -> true, new Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> {
                if (!material.toString().equals("gt6modern:bone")) return false;
                return StoneLayerOreBlockResolver.resolve(window[3], false, material, small)
                    .map(state -> {
                        placed.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
                        placed.add(BuiltInRegistries.ITEM.getKey(state.getBlock().asItem()).toString());
                        return true;
                    }).orElse(false);
            });
        assertEquals(List.of("gt6modern:stone_layer_limestone__bone_ore",
            "gt6modern:stone_layer_limestone__bone_ore"), placed);
    }
}
