// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Focused tests for the newly added partial-extraction and filter-cleanup domain APIs on
 * {@link MassStorageState}: {@code extractPartial}, {@code clearFilterIfEmpty} and their
 * interaction with restore/snapshot, sealing and normalization.
 */
class MassStorageToolExtractionTest {

    private static MassStorageState<String> stateWith(String key, long units, int whole, long partial, int mode) {
        MassStorageState<String> state = new MassStorageState<>(10);
        state.restore(new MassStorageState.Snapshot<>(
                MassStorageState.SCHEMA_VERSION, 10, key, units, whole, partial, mode));
        return state;
    }

    private static MassStorageState.Snapshot<String> snap(
            String key, long units, int whole, long partial, int mode) {
        return new MassStorageState.Snapshot<>(
                MassStorageState.SCHEMA_VERSION, 10, key, units, whole, partial, mode);
    }

    @Test
    void extractPartialSimulateAndActualBoundedByPendingUnits() {
        MassStorageState<String> state = stateWith("key", 36L, 2, 10L, 0);
        MassStorageState.Snapshot<String> before = state.snapshot();

        assertEquals(4L, state.extractPartial(4L, true));
        assertEquals(before, state.snapshot());

        assertEquals(0L, state.extractPartial(0L, false));
        assertEquals(0L, state.extractPartial(-3L, false));
        assertEquals(before, state.snapshot());

        assertEquals(9L, state.extractPartial(9L, false));
        assertEquals(1L, state.partialUnits());
        assertEquals(2, state.wholeCount());
        assertEquals("key", state.filter());
        assertFalse(state.clearFilterIfEmpty());
    }

    @Test
    void residualPartialBlocksFilterClearUntilRemoved() {
        MassStorageState<String> state = stateWith("key", 36L, 2, 1L,
                MassStorageState.MODE_RESET_FILTER);

        assertEquals(2, state.extract(2, false));
        assertEquals(0, state.wholeCount());
        assertEquals(1L, state.partialUnits());
        assertEquals("key", state.filter());
        assertFalse(state.clearFilterIfEmpty());

        assertEquals(1L, state.extractPartial(1L, false));
        assertEquals(0L, state.partialUnits());
        assertNull(state.filter());
        assertEquals(0L, state.unitsPerItem());
    }

    @Test
    void explicitFilterClearOnceAndModePreserved() {
        MassStorageState<String> state = stateWith("key", 36L, 1, 2L,
                MassStorageState.MODE_AUTO_OUTPUT);

        assertFalse(state.clearFilterIfEmpty());
        assertEquals(1, state.extract(1, false));
        assertFalse(state.clearFilterIfEmpty());

        assertEquals(2L, state.extractPartial(2L, false));
        assertTrue(state.clearFilterIfEmpty());
        assertFalse(state.clearFilterIfEmpty());
        assertEquals(MassStorageState.MODE_AUTO_OUTPUT, state.mode());
        assertNull(state.filter());
    }

    @Test
    void sealedBlocksPartialAndClearWithoutMutating() {
        MassStorageState<String> state = stateWith("key", 36L, 3, 7L,
                MassStorageState.MODE_SEALED);
        MassStorageState.Snapshot<String> sealedBefore = state.snapshot();

        assertEquals(0L, state.extractPartial(5L, false));
        assertEquals(0L, state.extractPartial(5L, true));
        assertFalse(state.clearFilterIfEmpty());
        assertEquals(sealedBefore, state.snapshot());

        state.setMode(0);
        assertEquals(7L, state.extractPartial(Long.MAX_VALUE, false));
        assertEquals(0L, state.partialUnits());
        assertEquals(7L, sealedBefore.partialUnits());
        assertEquals(3, state.wholeCount());
        assertEquals(0, state.normalize());
    }
}
