// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class TransportConnectionGeometryTest {
    @Test
    void centerIsHalfBlockAndEachArmReachesItsBoundary() {
        var center = TransportConnectionGeometry.shape(0).bounds();
        assertEquals(0.25, center.minX);
        assertEquals(0.75, center.maxX);
        assertEquals(0.25, center.minY);
        assertEquals(0.75, center.maxY);
        assertEquals(0.25, center.minZ);
        assertEquals(0.75, center.maxZ);

        for (Direction direction : Direction.values()) {
            var bounds = TransportConnectionGeometry.shape(1 << direction.ordinal()).bounds();
            switch (direction) {
                case DOWN -> assertEquals(0.0, bounds.minY);
                case UP -> assertEquals(1.0, bounds.maxY);
                case NORTH -> assertEquals(0.0, bounds.minZ);
                case SOUTH -> assertEquals(1.0, bounds.maxZ);
                case WEST -> assertEquals(0.0, bounds.minX);
                case EAST -> assertEquals(1.0, bounds.maxX);
            }
        }
    }

    @Test
    void allConnectionMasksAreValidCachedShapes() {
        for (int diameter = 1; diameter <= 16; diameter++) {
            for (int mask = 0; mask < 64; mask++) {
                assertTrue(!TransportConnectionGeometry.shape(mask, diameter).isEmpty());
            }
        }
        assertThrows(
            IllegalArgumentException.class,
            () -> TransportConnectionGeometry.shape(64)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> TransportConnectionGeometry.shape(0, 0)
        );
    }

    @Test
    void catalogDiametersProduceExactCenteredBounds() {
        var twoPixel = TransportConnectionGeometry.shape(0, 2).bounds();
        assertEquals(7.0 / 16.0, twoPixel.minX);
        assertEquals(9.0 / 16.0, twoPixel.maxX);
        var full = TransportConnectionGeometry.shape(0, 16).bounds();
        assertEquals(0.0, full.minX);
        assertEquals(1.0, full.maxX);
    }
}
