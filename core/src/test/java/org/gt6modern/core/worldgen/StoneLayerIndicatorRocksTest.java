// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Mutation-sensitive replay of WorldgenStoneLayers L80-L94/L177-L190. */
class StoneLayerIndicatorRocksTest {
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");

    @Test
    void eligibleHostConsumesOne128GateAndHitThenConsumesPayloadBoolean() {
        var state = new StoneLayerIndicatorRocks.ColumnState();
        state.markEligibleHost();
        state.recordLayerRock(BASALT);
        state.recordIndicatorOre(GOLD);
        ScriptedRandom random = new ScriptedRandom(List.of(0), List.of(true));
        AtomicReference<MaterialId> payload = new AtomicReference<>();

        assertTrue(state.trySurface(true, random, material -> {
            payload.set(material);
            return true;
        }));

        assertEquals(List.of("int:128", "boolean"), random.calls);
        assertEquals(GOLD, payload.get());
        assertFalse(state.canPlaceRock());
        assertNull(state.lastIndicatorOre());
    }

    @Test
    void falsePayloadBooleanAndMissingOreBothChooseTheLatestLayerRock() {
        var withOre = armed(BASALT, GOLD);
        AtomicReference<MaterialId> first = new AtomicReference<>();
        assertTrue(withOre.trySurface(
            true,
            new ScriptedRandom(List.of(0), List.of(false)),
            material -> {
                first.set(material);
                return true;
            }
        ));
        assertEquals(BASALT, first.get());

        var withoutOre = armed(BASALT, null);
        ScriptedRandom random = new ScriptedRandom(List.of(0), List.of(true));
        AtomicReference<MaterialId> second = new AtomicReference<>();
        assertTrue(withoutOre.trySurface(true, random, material -> {
            second.set(material);
            return true;
        }));
        assertEquals(BASALT, second.get());
        // Legacy evaluates nextBoolean before testing tLastOre != null.
        assertEquals(List.of("int:128", "boolean"), random.calls);
    }

    @Test
    void missFailureAndLiquidSurfaceAreNoOpAndStillConsumeTheSurfaceState() {
        var missed = armed(BASALT, GOLD);
        ScriptedRandom missRandom = new ScriptedRandom(List.of(1), List.of());
        assertFalse(missed.trySurface(true, missRandom, material -> {
            throw new AssertionError("miss must not place");
        }));
        assertEquals(List.of("int:128"), missRandom.calls);
        assertFalse(missed.trySurface(true, new ScriptedRandom(List.of(), List.of()), material -> true));

        var failed = armed(BASALT, GOLD);
        ScriptedRandom failedRandom = new ScriptedRandom(List.of(0), List.of(true));
        assertFalse(failed.trySurface(true, failedRandom, material -> false));
        assertEquals(List.of("int:128", "boolean"), failedRandom.calls);
        assertFalse(failed.canPlaceRock());
        assertNull(failed.lastIndicatorOre());

        var liquid = armed(BASALT, GOLD);
        ScriptedRandom liquidRandom = new ScriptedRandom(List.of(), List.of());
        assertFalse(liquid.trySurface(false, liquidRandom, material -> true));
        assertEquals(List.of(), liquidRandom.calls);
        assertFalse(liquid.canPlaceRock());
        assertNull(liquid.lastIndicatorOre());
    }

    @Test
    void opaqueAndNonOpaqueHostRulesMirrorTheLegacyResetAsymmetry() {
        var state = armed(BASALT, GOLD);
        state.markOpaqueGround(false);
        assertFalse(state.canPlaceRock());
        assertEquals(GOLD, state.lastIndicatorOre());

        state.markOpaqueGround(true);
        AtomicReference<MaterialId> payload = new AtomicReference<>();
        assertTrue(state.trySurface(
            true,
            new ScriptedRandom(List.of(0), List.of(true)),
            material -> {
                payload.set(material);
                return true;
            }
        ));
        assertEquals(GOLD, payload.get());

        state = armed(BASALT, GOLD);
        state.markNonOpaqueBarrier();
        state.markOpaqueGround(true);
        payload.set(null);
        assertTrue(state.trySurface(
            true,
            new ScriptedRandom(List.of(0), List.of(true)),
            material -> {
                payload.set(material);
                return true;
            }
        ));
        assertEquals(BASALT, payload.get());
    }

    @Test
    void initialBedrockSurfacePayloadIsDeepslate() {
        var state = new StoneLayerIndicatorRocks.ColumnState();
        state.markEligibleHost();
        AtomicReference<MaterialId> payload = new AtomicReference<>();
        assertTrue(state.trySurface(
            true,
            new ScriptedRandom(List.of(0), List.of(false)),
            material -> {
                payload.set(material);
                return true;
            }
        ));
        assertEquals(StoneLayerIndicatorRocks.INITIAL_ROCK, payload.get());
    }

    private static StoneLayerIndicatorRocks.ColumnState armed(
        MaterialId rock,
        MaterialId ore
    ) {
        var state = new StoneLayerIndicatorRocks.ColumnState();
        state.markEligibleHost();
        state.recordLayerRock(rock);
        if (ore != null) {
            state.recordIndicatorOre(ore);
        }
        return state;
    }

    private static final class ScriptedRandom extends Random {
        private final Queue<Integer> ints;
        private final Queue<Boolean> booleans;
        private final List<String> calls = new ArrayList<>();

        private ScriptedRandom(List<Integer> ints, List<Boolean> booleans) {
            this.ints = new ArrayDeque<>(ints);
            this.booleans = new ArrayDeque<>(booleans);
        }

        @Override
        public int nextInt(int bound) {
            calls.add("int:" + bound);
            int value = ints.remove();
            if (value < 0 || value >= bound) {
                throw new AssertionError("scripted value outside bound");
            }
            return value;
        }

        @Override
        public boolean nextBoolean() {
            calls.add("boolean");
            return booleans.remove();
        }
    }
}
