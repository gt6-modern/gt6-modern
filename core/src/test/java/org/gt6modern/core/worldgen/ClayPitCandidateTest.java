// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ClayPitCandidateTest {
    @Test
    void candidateKeepsTheLegacyAnchorAndCenterRelativeToItsSchedulingChunk() {
        ClayPitCandidate candidate = new ClayPitCandidate(3, -2);

        assertEquals(32, candidate.anchorBlockX());
        assertEquals(-48, candidate.anchorBlockZ());
        assertEquals(55, candidate.centerBlockX());
        assertEquals(-25, candidate.centerBlockZ());
    }

    @Test
    void currentChunkReplaysExactlyNineStableCandidates() {
        List<ClayPitCandidate> candidates = ClayPitCandidate.candidatesIntersectingChunk(4, -7);

        assertEquals(9, candidates.size());
        assertEquals(new ClayPitCandidate(3, -8), candidates.getFirst());
        assertEquals(new ClayPitCandidate(5, -6), candidates.getLast());
        assertEquals(candidates.stream().sorted().toList(), candidates);
    }

    @Test
    void selectionIsStableAndHonoursTheChanceDividerContract() {
        ClayPitCandidate candidate = new ClayPitCandidate(12, -9);

        assertFalse(candidate.isSelected(602_214_076_000L, 1, 320));
        assertTrue(new ClayPitCandidate(-7, 9).isSelected(602_214_076_000L, 1, 320));
        assertFalse(candidate.isSelected(602_214_076_000L, 0, 320));
        assertTrue(candidate.isSelected(602_214_076_000L, 320, 320));

        long selected = 0;
        for (int chunkX = -160; chunkX < 160; chunkX++) {
            for (int chunkZ = -160; chunkZ < 160; chunkZ++) {
                if (new ClayPitCandidate(chunkX, chunkZ).isSelected(
                    602_214_076_000L,
                    1,
                    320
                )) {
                    selected++;
                }
            }
        }
        assertTrue(selected >= 260 && selected <= 380, "selected=" + selected);
    }
}
