// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class TransportAttachmentGeometryTest {
    @Test
    void everyPanelIsTwoPixelsDeepAndCoversItsWholeFace() {
        for (Direction direction : Direction.values()) {
            var bounds = TransportAttachmentGeometry.panel(direction).bounds();
            switch (direction) {
                case DOWN -> {
                    assertEquals(0.0, bounds.minY);
                    assertEquals(0.125, bounds.maxY);
                }
                case UP -> {
                    assertEquals(0.875, bounds.minY);
                    assertEquals(1.0, bounds.maxY);
                }
                case NORTH -> {
                    assertEquals(0.0, bounds.minZ);
                    assertEquals(0.125, bounds.maxZ);
                }
                case SOUTH -> {
                    assertEquals(0.875, bounds.minZ);
                    assertEquals(1.0, bounds.maxZ);
                }
                case WEST -> {
                    assertEquals(0.0, bounds.minX);
                    assertEquals(0.125, bounds.maxX);
                }
                case EAST -> {
                    assertEquals(0.875, bounds.minX);
                    assertEquals(1.0, bounds.maxX);
                }
            }
        }
    }
}
