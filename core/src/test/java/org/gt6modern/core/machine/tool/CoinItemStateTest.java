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
        assertEquals(1, state.schemaVersion());
        assertEquals(IRON, state.materialId());
        assertEquals(true, state.unique());
        assertEquals(rows(100), state.frontRows());
        assertEquals(rows(200), state.backRows());
    }

    @Test
    void rowValueBoundsAreInclusive() {
        new CoinItemState(1, IRON, false, rows(0), rows(65_535));
        new CoinItemState(1, IRON, false, rows(65_535), rows(0));
    }

    @Test
    void wrongSchemaVersionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(0, IRON, false, rows(0), rows(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(2, IRON, false, rows(0), rows(0)));
    }

    @Test
    void exactlySixteenRowsPerFaceAreRequired() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, Collections.nCopies(15, 0), rows(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, Collections.nCopies(17, 0), rows(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), Collections.nCopies(15, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), Collections.nCopies(17, 0)));
    }

    @Test
    void outOfRangeRowValueIsRejected() {
        List<Integer> negative = new ArrayList<>(rows(0));
        negative.set(0, -1);
        List<Integer> tooLarge = new ArrayList<>(rows(0));
        tooLarge.set(15, 65_536);
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, negative, rows(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), tooLarge));
    }

    @Test
    void nullMaterialOrRowListsAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, null, false, rows(0), rows(0)));
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, IRON, false, null, rows(0)));
        assertThrows(NullPointerException.class,
                () -> new CoinItemState(1, IRON, false, rows(0), null));
    }

    @Test
    void rowsAreDefensivelyCopiedAndImmutable() {
        List<Integer> front = new ArrayList<>(rows(1));
        List<Integer> back = new ArrayList<>(rows(2));
        CoinItemState state = new CoinItemState(1, IRON, false, front, back);
        front.clear();
        back.clear();
        assertEquals(rows(1), state.frontRows());
        assertEquals(rows(2), state.backRows());
        assertThrows(UnsupportedOperationException.class, () -> state.frontRows().add(0));
    }
}
