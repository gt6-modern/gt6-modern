// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link BronzeDrumState}: insert/extract/extractAny/snapshot/restore with
 * capacity clamping, identity locking, simulation conservation, per-definition fluid gating
 * (Bronze/Invar/Stainless) and fail-closed restore validation. */
class BronzeDrumStateTest {
    private static CeramicJugFluid fluid(String path, long amount) {
        return fluid(path, amount, false, false, false, false, 300L);
    }

    private static CeramicJugFluid fluid(String path, long amount, boolean acid, boolean plasma,
            boolean magic, boolean powerConducting, long temperatureKelvin) {
        return new CeramicJugFluid(new FluidId("gt6modern", path), amount,
            CeramicJugFluid.Phase.LIQUID, acid, plasma, magic, powerConducting,
            temperatureKelvin, "c:" + path);
    }

    @Test
    void defaultDrumIsBronzeAndStartsEmpty() {
        assertTrue(new BronzeDrumState().contents().isEmpty());
    }

    @Test
    void insertWithinCapacityThenClamps() {
        BronzeDrumState state = new BronzeDrumState();
        assertEquals(40_000L, state.insert(fluid("water", 40_000), false));
        assertEquals(24_000L, state.insert(fluid("water", 40_000), false));
        assertEquals(64_000L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertRejectsDifferentIdentity() {
        BronzeDrumState state = new BronzeDrumState();
        state.insert(fluid("water", 1_000), false);
        assertEquals(0L, state.insert(fluid("lava", 100), false));
        assertEquals(1_000L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertRejectsDisallowedFluids() {
        assertTrue(insertRejected(fluid("acid", 100, true, false, false, false, 300L)));
        assertTrue(insertRejected(fluid("p", 100, false, true, false, false, 300L)));
        assertTrue(insertRejected(fluid("m", 100, false, false, true, false, 300L)));
        assertTrue(insertRejected(fluid("c", 100, false, false, false, true, 300L)));
        assertTrue(insertRejected(fluid("h", 100, false, false, false, false, 1_696L)));
    }

    private static boolean insertRejected(CeramicJugFluid offered) {
        BronzeDrumState state = new BronzeDrumState();
        return state.insert(offered, false) == 0 && state.contents().isEmpty();
    }

    @Test
    void insertSimulateDoesNotMutate() {
        BronzeDrumState state = new BronzeDrumState();
        assertEquals(1_000L, state.insert(fluid("water", 1_000), true));
        assertTrue(state.contents().isEmpty());
    }

    @Test
    void extractByIdentityAndDrain() {
        BronzeDrumState state = new BronzeDrumState();
        state.insert(fluid("water", 1_000), false);
        assertEquals(0L, state.extract(fluid("lava", 100), false));
        assertEquals(0L, state.extract(null, false));
        assertEquals(300L, state.extract(fluid("water", 300), false));
        assertEquals(700L, state.contents().orElseThrow().amountMb());
        assertEquals(700L, state.extract(fluid("water", 700), false));
        assertTrue(state.contents().isEmpty());
        assertEquals(0L, state.extract(fluid("water", 10), false));
    }

    @Test
    void extractAnyCapsToRequestedAndHandlesEmpty() {
        BronzeDrumState state = new BronzeDrumState();
        assertEquals(0L, state.extractAny(100, false));
        state.insert(fluid("water", 1_000), false);
        assertEquals(0L, state.extractAny(0, false));
        assertEquals(400L, state.extractAny(400, false));
        assertEquals(600L, state.contents().orElseThrow().amountMb());
        assertEquals(600L, state.extractAny(10_000, false));
        assertTrue(state.contents().isEmpty());
    }

    @Test
    void simulatedExtractionConservesContents() {
        BronzeDrumState state = new BronzeDrumState();
        state.insert(fluid("water", 1_000), false);
        BronzeDrumSnapshot before = state.snapshot();
        assertEquals(400L, state.extract(fluid("water", 400), true));
        assertEquals(400L, state.extractAny(400, true));
        assertEquals(before, state.snapshot(), "simulated extraction must not change stored fluid");
        assertEquals(1_000L, state.contents().orElseThrow().amountMb());
        assertEquals(400L, state.extract(fluid("water", 400), false));
        assertEquals(600L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void invarAcceptsHotterFluidThatBronzeRejects() {
        CeramicJugFluid hot = fluid("hot", 100, false, false, false, false, 2_000L);
        assertEquals(0L, new BronzeDrumState().insert(hot, false));
        assertEquals(100L, new BronzeDrumState(BronzeDrumDefinition.INVAR).insert(hot, false));
    }

    @Test
    void stainlessAcceptsAcidThatBronzeRejects() {
        CeramicJugFluid acid = fluid("acid", 100, true, false, false, false, 300L);
        assertEquals(0L, new BronzeDrumState().insert(acid, false));
        assertEquals(100L, new BronzeDrumState(BronzeDrumDefinition.STAINLESS_STEEL).insert(acid, false));
    }

    @Test
    void snapshotRoundTripsThroughRestore() {
        BronzeDrumState state = new BronzeDrumState();
        state.insert(fluid("water", 1_000), false);
        BronzeDrumSnapshot snapshot = state.snapshot();
        assertEquals(BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, snapshot.schemaVersion());
        assertEquals(1_000L, snapshot.contents().orElseThrow().amountMb());
        BronzeDrumState restored = new BronzeDrumState();
        restored.restore(snapshot);
        assertEquals(1_000L, restored.contents().orElseThrow().amountMb());
    }

    @Test
    void restoreFailsClosed() {
        BronzeDrumState state = new BronzeDrumState();
        assertThrows(IllegalArgumentException.class, () -> state.restore(null));
        assertThrows(IllegalArgumentException.class,
                () -> state.restore(new BronzeDrumSnapshot(2, Optional.empty())));
        assertThrows(IllegalArgumentException.class,
                () -> state.restore(new BronzeDrumSnapshot(
                        BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, Optional.of(fluid("water", 70_000)))));
        assertThrows(IllegalArgumentException.class,
                () -> state.restore(new BronzeDrumSnapshot(
                        BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION,
                        Optional.of(fluid("acid", 100, true, false, false, false, 300L)))));
    }
}
