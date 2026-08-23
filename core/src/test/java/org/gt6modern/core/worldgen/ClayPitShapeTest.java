// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClayPitShapeTest {
    @Test
    void shapeIsTheExactMeasuredLegacyMask() {
        assertEquals(48, ClayPitShape.SIZE);
        assertEquals(2_032, ClayPitShape.columnCount());
        assertTrue(ClayPitShape.contains(0, 16));
        assertTrue(ClayPitShape.contains(47, 31));
        assertTrue(ClayPitShape.contains(24, 0));
        assertTrue(ClayPitShape.contains(24, 47));
        assertFalse(ClayPitShape.contains(0, 15));
        assertFalse(ClayPitShape.contains(47, 32));
        assertFalse(ClayPitShape.contains(-1, 24));
        assertFalse(ClayPitShape.contains(48, 24));
    }
}
