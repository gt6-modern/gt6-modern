// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class CompleteStoneLayerSourceParityTest {
    @Test
    void naturalSamplesSelectThePinnedSourceShareHostAndNoDeepBehavior() throws Exception {
        // Reviewed fixture follows Loader_Worldgen L110-L472 and the exact
        // clean-install fallback constructors in StoneLayer L55-L123.
        try (var reader = new BufferedReader(new InputStreamReader(
            getClass().getResourceAsStream("complete-stone-layers.tsv"), StandardCharsets.UTF_8))) {
            var expected = reader.lines().filter(line -> !line.startsWith("#") && !line.isBlank())
                .map(line -> line.split("\t")).toList();
            var layers = OverworldStoneLayers.layers();
            var noise = new StoneLayerNoise(42, 0);
            var reached = new java.util.HashSet<Integer>();
            for (int x = -8192; x < 8192; x += 97) {
                for (int z = -8192; z < 8192; z += 179) {
                    for (int y = -60; y < 128; y += 31) {
                        int sourceIndex = noise.index(x, y, z, 123);
                        reached.add(sourceIndex);
                        var source = expected.get(sourceIndex);
                        var actual = layers.get(noise.index(x, y, z, layers.size()));
                        String context = "source L" + source[1] + " at " + x + "/" + y + "/" + z;
                        assertEquals(source[2], actual.material().toString(), context);
                        assertEquals(source[3], actual.stoneBlock().toString(), context);
                        assertEquals(Boolean.parseBoolean(source[4]), actual.noDeep(), context);
                    }
                }
            }
            assertEquals(123, reached.size(), "Every weighted source share must be sampled");
        }
    }
}
