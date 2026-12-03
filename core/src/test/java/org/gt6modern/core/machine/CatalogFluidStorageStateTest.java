// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CatalogFluidStorageState} (zero test references): its insert/
 * extract/restore container contract, including capacity clamping, identity locking, filter
 * retention, simulation and fail-closed restore validation. */
class CatalogFluidStorageStateTest {
    private static final CatalogFluidStorageDefinition PLAIN =
        new CatalogFluidStorageDefinition(1, 1000L, 500L,
            false, false, false, false, false, false, false);
    private static final CatalogFluidStorageDefinition FILTERING =
        new CatalogFluidStorageDefinition(2, 1000L, 500L,
            false, false, false, false, false, false, true);

    private static CeramicJugFluid fluid(String path, long amount) {
        return fluid(path, amount, false);
    }

    private static CeramicJugFluid fluid(String path, long amount, boolean acid) {
        return new CeramicJugFluid(new FluidId("gt6modern", path), amount,
            CeramicJugFluid.Phase.LIQUID, acid, false, false, false, 300L, "c:" + path);
    }

    @Test
    void insertWithinCapacity() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertEquals(300L, state.insert(fluid("water", 300), false, false));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertClampsToRemainingCapacity() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(700L, state.insert(fluid("water", 900), false, false));
        assertEquals(1000L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertRejectsDifferentIdentity() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(0L, state.insert(fluid("lava", 100), false, false));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertSimulateDoesNotMutate() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertEquals(500L, state.insert(fluid("water", 500), false, true));
        assertTrue(state.contents().isEmpty());
    }

    @Test
    void insertRejectsUnacceptedFluid() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN); // acidProof=false
        assertEquals(0L, state.insert(fluid("acid", 100, true), false, false));
        assertTrue(state.contents().isEmpty());
    }

    @Test
    void extractPartialThenFullDrainThenEmpty() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(100L, state.extract(100, false));
        assertEquals(200L, state.contents().orElseThrow().amountMb());
        assertEquals(200L, state.extract(200, false));
        assertTrue(state.contents().isEmpty());
        assertEquals(0L, state.extract(50, false));
        assertEquals(0L, state.extract(0, false));
    }

    @Test
    void extractSimulateDoesNotMutate() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(100L, state.extract(100, true));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void filteringContainerRejectsDifferentIdentity() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(FILTERING);
        state.insert(fluid("water", 300), false, false);
        assertEquals(0L, state.insert(fluid("lava", 100), false, false));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void restoreValidatesContentsAndFilter() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertThrows(IllegalArgumentException.class, () -> state.restore(fluid("water", 2000), false));
        assertThrows(IllegalArgumentException.class, () -> state.restore(fluid("acid", 100, true), false));
        state.restore(fluid("water", 500), false);
        assertEquals(500L, state.contents().orElseThrow().amountMb());
        assertThrows(IllegalArgumentException.class,
                () -> state.restore(fluid("water", 500), fluid("lava", 1), false));
    }

    @Test
    void definitionIsRequired() {
        assertThrows(NullPointerException.class, () -> new CatalogFluidStorageState(null));
    }
}
