// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class AttachmentFaceCoordinatesTest {
    @Test
    void everyFaceUsesTheLegacyFacingCoordinateOrientation() {
        assertCell(Direction.DOWN, 0.20, 0.00, 0.70, 3, 4);
        assertCell(Direction.UP, 0.20, 1.00, 0.70, 3, 11);
        assertCell(Direction.NORTH, 0.20, 0.70, 0.00, 12, 4);
        assertCell(Direction.SOUTH, 0.20, 0.70, 1.00, 3, 4);
        assertCell(Direction.WEST, 0.00, 0.70, 0.20, 3, 4);
        assertCell(Direction.EAST, 1.00, 0.70, 0.20, 12, 4);
    }

    @Test
    void boundaryCoordinatesAreClampedToTheSixteenCellGrid() {
        assertEquals(
            new AttachmentFaceCoordinates.Cell(15, 15),
            AttachmentFaceCoordinates.fromLocal(Direction.UP, 1.0, 1.0, 1.0)
        );
        assertEquals(
            new AttachmentFaceCoordinates.Cell(0, 0),
            AttachmentFaceCoordinates.fromLocal(Direction.UP, -1.0, 0.0, -1.0)
        );
    }

    private static void assertCell(
        Direction side,
        double x,
        double y,
        double z,
        int expectedU,
        int expectedV
    ) {
        assertEquals(
            new AttachmentFaceCoordinates.Cell(expectedU, expectedV),
            AttachmentFaceCoordinates.fromLocal(side, x, y, z)
        );
    }
}
