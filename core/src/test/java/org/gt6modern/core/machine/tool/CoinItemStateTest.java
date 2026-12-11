// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CoinItemState} (no dedicated core unit test): the versioned two-face
 * sixteen-row coin engraving that is persisted on the mold and its coin item. */
class CoinItemStateTest {
    private static final MaterialId IRON = MaterialId.gt6Modern("iron");

    private static List<Integer> rows(int value) {
        return Collections.nCopies(16, value);
    }

    @Test
    void validStateKeepsEngraving() {
        CoinItemState state = new CoinItemState(1, IRON, true, rows(100), rows(200));
        assertEquals(1, state.schemaVersion(), "schema version is carried through");
        assertEquals(IRON, state.materialId(), "material id is carried through");
        assertEquals(true, state.unique(), "the unique flag is carried through");
        assertEquals(rows(100), state.frontRows(), "front rows are carried through");
        assertEquals(rows(200), state.backRows(), "back rows are carried through");
    }

    @Test
    void rowValueBoundsAreInclusive() {
        new CoinItemState(1, IRON, false, rows(0), rows(65_535));
        new CoinItemState(1, IRON, false, rows(65_535), rows(0));
    }

    @Test
    void wrongSchemaVersionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(0, IRON, false, rows(0), rows(0)),
                "schema 0 is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(2, IRON, false, rows(0), rows(0)),
                "schema 2 is rejected");
    }

    @Test
    void exactlySixteenRowsPerFaceAreRequired() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, Collections.nCopies(15, 0), rows(0)),
                "15 front rows are rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, Collections.nCopies(17, 0), rows(0)),
                "17 front rows are rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), Collections.nCopies(15, 0)),
                "15 back rows are rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), Collections.nCopies(17, 0)),
                "17 back rows are rejected");
    }

    @Test
    void outOfRangeRowValueIsRejected() {
        List<Integer> negative = new ArrayList<>(rows(0));
        negative.set(0, -1);
        List<Integer> tooLarge = new ArrayList<>(rows(0));
        tooLarge.set(15, 65_536);
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, negative, rows(0)),
                "a negative front row value is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), tooLarge),
                "a back row value above 65535 is rejected");
    }

    @Test
    void nullMaterialOrRowListsAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, null, false, rows(0), rows(0)),
                "a null material is rejected");
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, IRON, false, null, rows(0)),
                "a null front row list is rejected");
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), null),
                "a null back row list is rejected");
    }

    @Test
    void rowsAreDefensivelyCopiedAndImmutable() {
        List<Integer> front = new ArrayList<>(rows(1));
        List<Integer> back = new ArrayList<>(rows(2));
        CoinItemState state = new CoinItemState(1, IRON, false, front, back);
        front.clear();
        back.clear();
        assertEquals(rows(1), state.frontRows(), "front rows survive a caller mutation");
        assertEquals(rows(2), state.backRows(), "back rows survive a caller mutation");
        assertThrows(UnsupportedOperationException.class, () -> state.frontRows().add(0),
                "the published front row list is immutable");
    }
}
