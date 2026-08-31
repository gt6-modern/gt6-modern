// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.junit.jupiter.api.Test;

/** Literal deterministic vector for the separate RNGSUS replacement. */
class StoneLayerRandomSmallGemSelectorTest {
    @Test
    void fixedSeedHasTheRecordedGateHitCountAndOrderedCandidates() {
        // Independently calculated literal vector: Java Random(seed) owns
        // exactly the 1/100 gates; the position-mixed selector owns candidate
        // identity and never advances that Random. The 1,000 synthetic block
        // positions are deliberately fixed so this is not a same-code replay.
        Random gateRandom = new Random(602_214_076_000L);
        var selector = new StoneLayerRandomSmallGemSelector(602_214_076_000L);
        List<String> hits = new ArrayList<>();
        for (int index = 0; index < 1_000; index++) {
            int x = (index & 15) - 8;
            int y = -60 + index % 247;
            int z = index / 16 - 300;
            RandomSmallGemOres.tryPlace(
                true, true, x, y, z,
                gateRandom::nextInt,
                selector,
                material -> hits.add(material.value().path())
            );
        }

        // The five gem slices expand the candidate list; the seeded
        // gate-hit trace follows the merged legacy-id order (re-recorded on
        // the merged tree).
        assertEquals(List.of(
            "andradite", "amethyst", "yellow_sapphire", "andradite",
            "grossular", "bixbite", "red_jasper", "brown_aventurine",
            "spessartine", "green_sapphire"
        ), hits);
    }
}
