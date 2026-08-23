// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClayPitShapeTest {
    @Test
    void shapeIsTheExactMeasuredLegacyMask() {
        int[] expectedLeftMargins = {
            16, 12, 8, 6, 4, 4, 3, 3, 2, 2, 2, 2, 1, 1, 1, 1,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 4, 4, 6, 8, 12, 16
        };

        assertEquals(48, ClayPitShape.SIZE);
        assertEquals(2_032, ClayPitShape.columnCount());
        for (int localX = 0; localX < ClayPitShape.SIZE; localX++) {
            int margin = expectedLeftMargins[localX];
            for (int localZ = 0; localZ < ClayPitShape.SIZE; localZ++) {
                assertEquals(
                    localZ >= margin && localZ < ClayPitShape.SIZE - margin,
                    ClayPitShape.contains(localX, localZ),
                    "mask mismatch at x=" + localX + ", z=" + localZ
                );
            }
        }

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
