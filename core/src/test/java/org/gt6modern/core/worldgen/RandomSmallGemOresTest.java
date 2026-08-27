// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Independent oracle locks for the W-F4 random-small-gem fallback. */
class RandomSmallGemOresTest {
    private static final class ScriptedRandom extends Random {
        private final int[] values;
        private final List<Integer> bounds = new ArrayList<>();
        private int index;

        ScriptedRandom(int... values) {
            this.values = values;
        }

        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (index >= values.length) {
                throw new AssertionError("unexpected random draw with bound " + bound);
            }
            int value = values[index++];
            if (value < 0 || value >= bound) {
                throw new AssertionError("scripted value outside bound: " + value + "/" + bound);
            }
            return value;
        }
    }

    @Test
    void candidateOrderMatchesTheRegisteredLegacyMaterialArraySlice() {
        // Independent literal oracle: Loader_Worldgen L877-L879 appends
        // MATERIAL_ARRAY flag entries in id order; these are the 25 that the
        // current small-ore registrations can resolve.
        List<String> expected = List.of(
            "emerald", "ruby", "sapphire", "green_sapphire", "topaz",
            "blue_topaz", "tanzanite", "peridot", "amethyst",
            "orange_sapphire", "yellow_sapphire", "aquamarine", "morganite",
            "blue_sapphire", "purple_sapphire", "heliodor", "goshenite",
            "bixbite", "maxixe", "almandine", "andradite", "grossular",
            "pyrope", "spessartine", "uvarovite"
        );
        assertEquals(expected, RandomSmallGemOres.MATERIALS.stream()
            .map(material -> material.value().path()).toList());
    }

    @Test
    void onlyAZeroOneHundredGateHitSelectsAndPlacesOneFixedOrderCandidate() {
        ScriptedRandom random = new ScriptedRandom(0, 4);
        List<MaterialId> placed = new ArrayList<>();

        assertTrue(RandomSmallGemOres.tryPlace(
            false, true, true, random, material -> {
                placed.add(material);
                return true;
            }
        ));

        assertEquals(List.of(100, RandomSmallGemOres.MATERIALS.size()), random.bounds);
        assertEquals(List.of(MaterialId.gt6Modern("topaz")), placed);
    }

    @Test
    void gateMissConsumesOnlyTheOneHundredRollAndDoesNotPlace() {
        ScriptedRandom random = new ScriptedRandom(1);
        assertFalse(RandomSmallGemOres.tryPlace(false, true, true, random, material -> true));
        assertEquals(List.of(100), random.bounds);
    }

    @Test
    void existingOreEqualNeighbourStrataOrMissingSmallHostConsumeNoRandomState() {
        for (boolean[] input : List.of(
            new boolean[] {true, true, true},
            new boolean[] {false, false, true},
            new boolean[] {false, true, false}
        )) {
            ScriptedRandom random = new ScriptedRandom();
            assertFalse(RandomSmallGemOres.tryPlace(
                input[0], input[1], input[2], random, material -> true
            ));
            assertTrue(random.bounds.isEmpty());
        }
    }

    @Test
    void placementResolverFailureFallsBackWithoutRetryingAnotherGem() {
        ScriptedRandom random = new ScriptedRandom(0, 0);
        List<MaterialId> attempted = new ArrayList<>();
        assertFalse(RandomSmallGemOres.tryPlace(false, true, true, random, material -> {
            attempted.add(material);
            return false;
        }));
        assertEquals(List.of(100, RandomSmallGemOres.MATERIALS.size()), random.bounds);
        assertEquals(List.of(RandomSmallGemOres.EMERALD), attempted);
    }

    @Test
    void fixedSeedProducesTheSameGateAndCandidateSequence() {
        List<String> first = draws(new Random(602_214_076_000L));
        List<String> second = draws(new Random(602_214_076_000L));
        assertEquals(first, second);
        assertFalse(first.isEmpty(), "fixed seed should include at least one 1/100 hit");
    }

    private static List<String> draws(Random random) {
        List<String> placed = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            RandomSmallGemOres.tryPlace(false, true, true, random,
                material -> placed.add(material.value().path()));
        }
        return placed;
    }
}
