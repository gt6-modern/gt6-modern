// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class StoneLayerExplicitTargetsTest {
    @Test
    void allNineSourceSitesPassTheirExactVanillaBlockToActualPlacement() {
        var layer = OverworldStoneLayers.layers().stream()
            .filter(value -> value.layerId().equals("stone_l162")).findFirst().orElseThrow();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        var placed = new ArrayList<String>();
        for (var site : layer.inlineSites().stream().filter(value -> value.explicitBlock().isPresent()).toList()) {
            StoneLayerOreSelector.selectWindow(false, window, List.of(site),
                site.minimumYInclusive(), group -> true, new Random(0) {
                    @Override public int nextInt(int bound) { return 0; }
                }, new StoneLayerOreSelector.OrePlacement() {
                    @Override public boolean place(MaterialId material, boolean small) {
                        placed.add("incorrect_material_only:" + material);
                        return true;
                    }
                    @Override public boolean place(StoneLayerOreSite selected, boolean small) {
                        placed.add(selected.explicitBlock().orElseThrow().toString());
                        return true;
                    }
                });
        }
        assertEquals(List.of("minecraft:emerald_ore", "minecraft:diamond_ore",
            "minecraft:lapis_ore", "minecraft:redstone_ore", "minecraft:gold_ore",
            "minecraft:gold_ore", "minecraft:iron_ore", "minecraft:coal_ore",
            "minecraft:infested_stone"), placed);
    }
}
