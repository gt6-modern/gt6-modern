// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127G task 7 (D093): the 8-entry Overworld stone-layer slice locked in
 * legacy first-appearance order, plus regression locks for the verbatim
 * legacy noise port (NoiseGenerator.java).
 */
class OverworldStoneLayersTest {

    @Test
    void sliceLocksLegacyFirstAppearanceOrderAndIdentities() {
        List<StoneLayerDefinition> layers = OverworldStoneLayers.layers();
        assertEquals(8, layers.size());
        // Legacy Loader_Worldgen.java first own-identity appearances:
        // L231 Basalt, L259 Andesite, L278 Marble, L297 Limestone, L342
        // GraniteBlack, L357 GraniteRed, L367 Granite, L384 Diorite.
        assertEquals(
            List.of(
                "basalt", "andesite", "marble", "limestone",
                "granite_black", "granite_red", "granite", "diorite"
            ),
            layers.stream().map(StoneLayerDefinition::layerId).toList()
        );
        for (StoneLayerDefinition layer : layers) {
            String path = layer.material().value().path();
            assertEquals("gt6modern:" + path, layer.stoneBlock().toString());
            assertEquals("gt6modern:deepslate_" + path, layer.deepslateBlock().toString());
        }
    }

    @Test
    void everyNoiseIndexIsReachableAndBoundedForTheSlice() {
        StoneLayerNoise noise = new StoneLayerNoise(602214076000L, 0);
        Set<Integer> reached = new HashSet<>();
        for (int x = 0; x < 256; x++) {
            for (int z = 0; z < 256; z += 3) {
                for (int y = -60; y < 128; y += 5) {
                    int index = noise.index(x, y, z, 8);
                    assertTrue(index >= 0 && index < 8, () -> "index out of bounds: " + index);
                    reached.add(index);
                }
            }
        }
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7), reached);
    }

    @Test
    void noiseIsDeterministicAcrossInstancesWithTheSameSeed() {
        // Regression lock for the verbatim CELL_3D port: two instances with
        // the same (seed, dimension) must agree bit-for-bit, and the sampled
        // values below are frozen so any accidental table edit fails here.
        StoneLayerNoise first = new StoneLayerNoise(42L, 0);
        StoneLayerNoise second = new StoneLayerNoise(42L, 0);
        for (int x = -64; x < 64; x += 7) {
            for (int y = -60; y < 120; y += 11) {
                for (int z = -64; z < 64; z += 13) {
                    int expected = first.index(x, y, z, 8);
                    int actual = second.index(x, y, z, 8);
                    assertEquals(
                        expected,
                        actual,
                        "drift at " + x + "," + y + "," + z
                    );
                }
            }
        }
        // Frozen spot values (seed 42, dimension 0), computed from the ported
        // table on 2026-08-23; NoiseGenerator.java L110-141 is the source.
        // Bit-parity evidence: a 200,000-point randomized diff against the
        // legacy NoiseGenerator (World constructor stubbed) reported zero
        // float-bit mismatches (task-7 report).
        assertEquals(0.77951455f, first.get(37, 11, 5), 0.0000001f);
        assertEquals(0.5f, first.get(-13, 40, 99), 0.0000001f);
        assertEquals(0.32782295f, first.get(100, 64, 100), 0.0000001f);
        assertEquals(-0.4158129f, first.get(-500, -32, 777), 0.0000001f);
    }

    @Test
    void verticalStrataEmergeFromTheSteeperYFrequency() {
        // Legacy mechanism: X/Z frequency 0.009 vs Y 0.075 - within one
        // column the selected index must change with Y (strata), while
        // neighbouring columns share long horizontal extents. Locking the
        // qualitative behaviour guards against a future frequency edit.
        StoneLayerNoise noise = new StoneLayerNoise(602214076000L, 0);
        Set<Integer> bands = new HashSet<>();
        for (int y = -60; y < 128; y++) {
            bands.add(noise.index(1024, y, 1024, 8));
        }
        Set<Integer> columnBands = Set.copyOf(bands);
        assertTrue(columnBands.size() >= 2, () -> "column shows no strata: " + columnBands);
    }
}
