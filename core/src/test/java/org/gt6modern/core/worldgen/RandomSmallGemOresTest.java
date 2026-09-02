// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Independent oracle locks for the W-F4 random-small-gem fallback. */
class RandomSmallGemOresTest {
    private static final class ScriptedGate implements RandomSmallGemOres.GateRollSource {
        private final int[] values;
        private final List<Integer> bounds = new ArrayList<>();
        private int index;

        ScriptedGate(int... values) {
            this.values = values;
        }

        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (index >= values.length) {
                throw new AssertionError("unexpected gate draw with bound " + bound);
            }
            int value = values[index++];
            if (value < 0 || value >= bound) {
                throw new AssertionError("scripted value outside bound: " + value + "/" + bound);
            }
            return value;
        }
    }

    private static final class RecordingCandidates
        implements RandomSmallGemOres.CandidateSelector {
        private final MaterialId material;
        private final List<String> calls = new ArrayList<>();

        RecordingCandidates(String materialPath) {
            material = MaterialId.gt6Modern(materialPath);
        }

        @Override
        public MaterialId select(int x, int y, int z) {
            calls.add(x + "," + y + "," + z);
            return material;
        }
    }

    @Test
    void candidateOrderMatchesTheRegisteredLegacyMaterialArraySlice() {
        // Independent literal oracle: Loader_Worldgen L877-L879 appends
        // MATERIAL_ARRAY flag entries in id order; these are the 30 that the
        // current small-ore registrations can resolve.
        List<String> expected = List.of(
            "emerald",
            "ruby",
            "balas_ruby",
            "sapphire",
            "green_sapphire",
            "topaz",
            "blue_topaz",
            "tanzanite",
            "red_jasper",
            "peridot",
            "opal",
            "amethyst",
            "orange_sapphire",
            "yellow_sapphire",
            "jade",
            "aquamarine",
            "morganite",
            "spinel",
            "blue_sapphire",
            "purple_sapphire",
            "heliodor",
            "goshenite",
            "bixbite",
            "maxixe",
            "onyx_red",
            "onyx_black",
            "amazonite",
            "hawk_s_eye",
            "black_eye",
            "tiger_iron",
            "red_fluorite",
            "pink_fluorite",
            "blue_fluorite",
            "green_fluorite",
            "black_fluorite",
            "white_fluorite",
            "yellow_fluorite",
            "orange_fluorite",
            "magenta_fluorite",
            "fluorite",
            "ocean_jasper",
            "rainforest_jasper",
            "blue_jasper",
            "green_jasper",
            "yellow_jasper",
            "tiger_eye",
            "cat_s_eye",
            "dragon_eye",
            "brown_aventurine",
            "yellow_aventurine",
            "green_aventurine",
            "black_aventurine",
            "blue_aventurine",
            "red_aventurine",
            "almandine",
            "andradite",
            "grossular",
            "pyrope",
            "spessartine",
            "uvarovite"
        );
        assertEquals(expected, RandomSmallGemOres.MATERIALS.stream()
            .map(material -> material.value().path()).toList());
    }

    @Test
    void gateHitUsesOneWorldgenDrawThenOnlyTheSeparateCandidateSource() {
        ScriptedGate gate = new ScriptedGate(0);
        RecordingCandidates candidates = new RecordingCandidates("topaz");
        List<MaterialId> placed = new ArrayList<>();

        assertTrue(RandomSmallGemOres.tryPlace(
            true, true, 12, -40, 7, gate, candidates, material -> {
                placed.add(material);
                return true;
            }
        ));

        assertEquals(List.of(100), gate.bounds);
        assertEquals(List.of("12,-40,7"), candidates.calls);
        assertEquals(List.of(MaterialId.gt6Modern("topaz")), placed);
    }

    @Test
    void ineligibleAndGateMissNeverAdvanceTheCandidateSource() {
        for (boolean[] input : List.of(
            new boolean[] {false, true},
            new boolean[] {true, false}
        )) {
            ScriptedGate gate = new ScriptedGate();
            RecordingCandidates candidates = new RecordingCandidates("emerald");
            assertFalse(RandomSmallGemOres.tryPlace(
                input[0], input[1], 0, 0, 0, gate, candidates, material -> true
            ));
            assertTrue(gate.bounds.isEmpty());
            assertTrue(candidates.calls.isEmpty());
        }

        ScriptedGate gate = new ScriptedGate(1);
        RecordingCandidates candidates = new RecordingCandidates("emerald");
        assertFalse(RandomSmallGemOres.tryPlace(
            true, true, 0, 0, 0, gate, candidates, material -> true
        ));
        assertEquals(List.of(100), gate.bounds);
        assertTrue(candidates.calls.isEmpty());
    }

    @Test
    void placementFailureDoesNotRetryAnotherCandidateOrAdvanceWorldgenAgain() {
        ScriptedGate gate = new ScriptedGate(0);
        RecordingCandidates candidates = new RecordingCandidates("emerald");
        List<MaterialId> attempted = new ArrayList<>();
        assertFalse(RandomSmallGemOres.tryPlace(
            true, true, 4, -55, 9, gate, candidates, material -> {
                attempted.add(material);
                return false;
            }
        ));
        assertEquals(List.of(100), gate.bounds);
        assertEquals(List.of("4,-55,9"), candidates.calls);
        assertEquals(List.of(RandomSmallGemOres.EMERALD), attempted);
    }
}
