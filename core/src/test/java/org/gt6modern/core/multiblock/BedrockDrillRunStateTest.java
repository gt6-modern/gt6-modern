// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class BedrockDrillRunStateTest {
    private static final MaterialId MALACHITE = MaterialId.gt6Modern("malachite");
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");
    private static final MaterialId COBALTITE = MaterialId.gt6Modern("cobaltite");
    private static final MaterialId BEDROCK_DUST = MaterialId.gt6Modern("bedrock");
    private static final BedrockDrillRunState.Spec SPEC =
        BedrockDrillRunState.Spec.forDimension(
            BedrockDrillRunState.OVERWORLD_STONES, Optional.of(BEDROCK_DUST));

    /** Deterministic roll source: a script, then a fixed fallback. */
    private static final class ScriptedRolls implements BedrockDrillRunState.RollSource {
        private final List<Integer> script;
        private int cursor;

        private ScriptedRolls(int... values) {
            this.script = new ArrayList<>();
            for (int value : values) {
                script.add(value);
            }
        }

        @Override
        public int nextInt(int bound) {
            int value = cursor < script.size() ? script.get(cursor) : 1;
            cursor++;
            if (value < 0) {
                throw new IllegalStateException("scripted roll must not be negative");
            }
            return Math.min(value, bound - 1);
        }
    }

    private static BedrockDrillRunState.Result run(
        List<MaterialId> materials,
        BedrockDrillRunState.Snapshot state,
        boolean outputOccupied,
        boolean formed,
        BedrockDrillRunState.RollSource rolls
    ) {
        return BedrockDrillRunState.tick(
            materials, SPEC, state, outputOccupied, formed, rolls,
            material -> material.equals(MALACHITE) ? List.of(COBALTITE, GOLD) : List.of(),
            BedrockDrillRunState.HexoriumSplit.NONE
        );
    }

    @Test
    void everyShortfallConsumesNothing() {
        var rich = new BedrockDrillRunState.Snapshot(32768L, 100, 0);
        assertFalse(run(List.of(MALACHITE), rich, false, false, new ScriptedRolls()).ran(),
            "an unformed structure must not run");
        assertFalse(run(List.of(MALACHITE),
            new BedrockDrillRunState.Snapshot(32767L, 100, 0), false, true,
            new ScriptedRolls()).ran(), "one RU below the legacy 32768 gate must not run");
        assertFalse(run(List.of(MALACHITE),
            new BedrockDrillRunState.Snapshot(40000L, 99, 0), false, true,
            new ScriptedRolls()).ran(), "99 mB is not the legacy all-or-nothing 100 mB");
        assertFalse(run(List.of(MALACHITE), rich, true, true, new ScriptedRolls()).ran(),
            "an occupied output slot stops the extraction");
    }

    @Test
    void fullResourcesPayExactlyOneLegacyRun() {
        var result = run(List.of(MALACHITE),
            new BedrockDrillRunState.Snapshot(32768L, 100, 0), false, true,
            new ScriptedRolls(1, 0, 1));

        assertTrue(result.ran());
        assertEquals(0L, result.state().energy(), "exactly 32768 RU per extraction");
        assertEquals(0, result.state().lubricant(), "exactly 100 mB per extraction");
        assertEquals(Optional.of(BedrockDrillRunState.Output.ore(MALACHITE)), result.output());
    }

    @Test
    void occupiedOutputRequestsTheUpwardMoveAndBlocksTheSameTick() {
        var state = new BedrockDrillRunState.Snapshot(32768L, 100, 0);
        var blocked = run(List.of(MALACHITE), state, true, true, new ScriptedRolls());
        assertTrue(blocked.autoOutputRequested(), "legacy moves the item into the inventory above");
        assertFalse(blocked.ran());
        assertEquals(state, blocked.state(), "no resource may be spent while the slot is occupied");

        // After the platform performed the move, legacy re-evaluates the same tick.
        var afterMove = run(List.of(MALACHITE), blocked.state(), false, true,
            new ScriptedRolls(1, 0, 1));
        assertTrue(afterMove.ran());
        assertFalse(afterMove.autoOutputRequested());
    }

    @Test
    void selectedOreIsExactlyTheSampledMaterial() {
        var result = run(List.of(GOLD, MALACHITE),
            new BedrockDrillRunState.Snapshot(32768L, 100, 0), false, true,
            new ScriptedRolls(1, 1, 1));

        assertEquals(Optional.of(BedrockDrillRunState.Output.ore(MALACHITE)), result.output(),
            "tSelector 1 must pick the second sampled material");
    }

    @Test
    void byproductRollSubstitutesTheSampledMaterial() {
        var result = run(List.of(MALACHITE),
            new BedrockDrillRunState.Snapshot(32768L, 100, 0), false, true,
            new ScriptedRolls(1, 0, 0, 1));

        assertEquals(Optional.of(BedrockDrillRunState.Output.byproduct(GOLD)), result.output(),
            "rng(32) == 0 must substitute from the material's byproduct list");
    }

    @Test
    void plainBedrockDepositOnlyEverProducesStone() {
        Map<BedrockDrillRunState.OutputForm, Integer> forms =
            new EnumMap<>(BedrockDrillRunState.OutputForm.class);
        Random random = new Random(20260928L);
        var state = new BedrockDrillRunState.Snapshot(32768L * 64, 100 * 64, 0);
        for (int attempt = 0; attempt < 64; attempt++) {
            var result = BedrockDrillRunState.tick(List.of(), SPEC, state, false, true,
                random::nextInt, BedrockDrillRunState.ByproductSource.NONE,
                BedrockDrillRunState.HexoriumSplit.NONE);
            assertTrue(result.ran());
            state = result.state();
            forms.merge(result.output().orElseThrow().form(), 1, Integer::sum);
        }
        assertEquals(Map.of(BedrockDrillRunState.OutputForm.STONE, 64), forms,
            "an empty material list can only produce the remembered stone type");
    }

    @Test
    void selectorBeyondTheMaterialListFallsThroughToTheStoneBranch() {
        var result = run(List.of(MALACHITE),
            new BedrockDrillRunState.Snapshot(32768L, 100, 1), false, true,
            new ScriptedRolls(1, 127, 1));

        assertEquals(Optional.of(BedrockDrillRunState.Output.stone(
            BedrockDrillRunState.StoneKind.COBBLED_DEEPSLATE)), result.output());
        assertEquals(0L, result.state().energy(), "resources are spent either way");
    }

    @Test
    void bedrockDustRollWinsTheStoneBranch() {
        var result = run(List.of(),
            new BedrockDrillRunState.Snapshot(32768L, 100, 0), false, true,
            new ScriptedRolls(1, 127, 0));

        assertEquals(Optional.of(BedrockDrillRunState.Output.bedrockDust(BEDROCK_DUST)),
            result.output());
    }

    @Test
    void hexoriumSplitFollowsTheLegacyTwentyWayTable() {
        MaterialId base = MaterialId.gt6Modern("hexorium");
        MaterialId[] variants = {
            MaterialId.gt6Modern("hexorium_white"),
            MaterialId.gt6Modern("hexorium_black"),
            MaterialId.gt6Modern("hexorium_red"),
            MaterialId.gt6Modern("hexorium_green"),
            MaterialId.gt6Modern("hexorium_blue")
        };
        BedrockDrillRunState.HexoriumSplit split = new BedrockDrillRunState.HexoriumSplit() {
            @Override
            public boolean isHexorium(MaterialId material) {
                return material.equals(base);
            }

            @Override
            public MaterialId split(int roll) {
                if (roll < 10) {
                    return variants[0];
                }
                if (roll < 17) {
                    return variants[1];
                }
                return variants[roll - 15];
            }
        };
        Map<MaterialId, Integer> histogram = new java.util.LinkedHashMap<>();
        Random random = new Random(4711L);
        var state = new BedrockDrillRunState.Snapshot(32768L * 400, 100 * 400, 0);
        List<MaterialId> saturated = java.util.Collections.nCopies(
            BedrockDrillRunState.SELECTOR_BOUND, base);
        for (int attempt = 0; attempt < 400; attempt++) {
            var result = BedrockDrillRunState.tick(saturated, SPEC, state, false, true,
                random::nextInt, BedrockDrillRunState.ByproductSource.NONE, split);
            state = result.state();
            histogram.merge(result.output().orElseThrow().material(), 1, Integer::sum);
        }
        assertEquals(400, histogram.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(5, histogram.size(), "every colour must be reachable: " + histogram);
        assertTrue(histogram.get(variants[0]) > histogram.get(variants[1]),
            "legacy favours white over black: " + histogram);
        assertTrue(histogram.get(variants[1]) > histogram.get(variants[2]),
            "legacy black outweighs each single-outcome colour: " + histogram);
    }

    @Test
    void stoneRerollAndPersistenceRoundTripAreDeterministic() {
        var state = new BedrockDrillRunState.Snapshot(32768L * 8, 100 * 8, 0);
        List<Integer> first = new ArrayList<>();
        List<Integer> second = new ArrayList<>();
        for (int attempt = 0; attempt < 8; attempt++) {
            Random a = new Random(99L);
            Random b = new Random(99L);
            var one = BedrockDrillRunState.tick(List.of(MALACHITE), SPEC, state, false, true,
                a::nextInt, BedrockDrillRunState.ByproductSource.NONE,
                BedrockDrillRunState.HexoriumSplit.NONE);
            var two = BedrockDrillRunState.tick(List.of(MALACHITE), SPEC, state, false, true,
                b::nextInt, BedrockDrillRunState.ByproductSource.NONE,
                BedrockDrillRunState.HexoriumSplit.NONE);
            assertEquals(one.output(), two.output());
            assertEquals(one.state(), two.state());
            first.add(one.output().orElseThrow().form().ordinal());
            second.add(two.output().orElseThrow().form().ordinal());
            state = one.state();
        }
        assertEquals(first, second, "a fixed seed must replay byte-for-byte");
    }

    @Test
    void runningPossibleMirrorsTheLegacyTankGate() {
        var full = new BedrockDrillRunState.Snapshot(32768L, 100, 0);
        var dry = new BedrockDrillRunState.Snapshot(32768L, 99, 0);
        assertTrue(BedrockDrillRunState.runningPossible(full, true, SPEC));
        assertFalse(BedrockDrillRunState.runningPossible(dry, true, SPEC));
        assertFalse(BedrockDrillRunState.runningPossible(full, false, SPEC));
    }
}
