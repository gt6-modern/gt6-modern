// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CompleteStoneLayerGenerationTest {
    @Test
    void chalkQuartziteInterfaceActuallyPlacesAsbestosAndRecordsItsIndicator() {
        var chalk = org.gt6modern.core.material.MaterialId.gt6Modern("chalk");
        var quartzite = org.gt6modern.core.material.MaterialId.gt6Modern("quartzite");
        var placed = new java.util.ArrayList<String>();
        var choice = StoneLayerOreSelector.select(false, chalk, chalk, quartzite, quartzite,
            java.util.List.of(), -40, group -> true, new java.util.Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> {
                placed.add(material.toString());
                return true;
            });
        assertEquals(java.util.List.of("gt6modern:asbestos"), placed);
        assertTrue(choice.orElseThrow().generateIndicators());
    }

    @Test
    void dolomiteInteriorActuallyPlacesBone() {
        var dolomite = org.gt6modern.core.material.MaterialId.gt6Modern("dolomite");
        var sites = OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals("limestone_sedimentary_5"))
            .findFirst().orElseThrow().inlineSites();
        var placed = new java.util.ArrayList<String>();
        StoneLayerOreSelector.select(false, dolomite, dolomite, dolomite, dolomite,
            sites, -20, group -> true, new java.util.Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> {
                placed.add(material + "/" + small);
                return true;
            });
        assertEquals(java.util.List.of("gt6modern:bone/false"), placed);
    }

    @Test
    void fixedNaturalNoiseScanSelectsTheTwoChalkSharesOnMarble() {
        // Pinned Loader_Worldgen L275/L276 occupy indices 50/51 of 123.
        // Missing either live share (or keeping the old 48-row slice) must
        // break actual sampled layer selection, not just a catalog count.
        var layers = OverworldStoneLayers.layers();
        var noise = new StoneLayerNoise(602214076000L, 0);
        var reachedChalkShares = new java.util.HashSet<String>();
        for (int x = -512; x <= 512; x += 16) {
            for (int z = -256; z <= 256; z += 16) {
                for (int y = -60; y <= 128; y += 4) {
                    var layer = layers.get(noise.index(x, y, z, layers.size()));
                    if (layer.material().toString().equals("gt6modern:chalk")) {
                        assertEquals("gt6modern:marble", layer.stoneBlock().toString());
                        reachedChalkShares.add(layer.layerId());
                    }
                }
            }
        }
        assertTrue(!reachedChalkShares.isEmpty(),
            "Natural layer selection never generates the missing Chalk semantics");
        assertEquals(2, reachedChalkShares.size(),
            "Both independently weighted Chalk rows must be reachable");
    }
}
