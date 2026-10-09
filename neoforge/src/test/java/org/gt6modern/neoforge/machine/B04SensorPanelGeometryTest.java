// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class B04SensorPanelGeometryTest {

    private static final double EPSILON = 1.0E-6;

    /** Raw block-local coordinates that map to face-local (u,v) for the given face. */
    private static double[] rawForFace(Direction side, double u, double v) {
        switch (side) {
            case DOWN:  return new double[] {u, 0.0, 1.0 - v};
            case UP:    return new double[] {u, 1.0, v};
            case NORTH: return new double[] {1.0 - u, 1.0 - v, 0.0};
            case SOUTH: return new double[] {u, 1.0 - v, 1.0};
            case WEST:  return new double[] {0.0, 1.0 - v, u};
            case EAST:  return new double[] {1.0, 1.0 - v, 1.0 - u};
            default:    throw new IllegalArgumentException("Unsupported side " + side);
        }
    }

    @Test
    void displayHitsForAllSixDirections() {
        for (Direction side : Direction.values()) {
            double[] r = rawForFace(side, 0.5, 0.2);
            assertTrue(SensorPanelInteractions.hitsDisplay(side, r[0], r[1], r[2]),
                "display should hit on " + side);
        }
    }

    @Test
    void displayBoundsAreInclusive() {
        double[] atMin = rawForFace(Direction.UP, 2.0 / 16.0, 2.0 / 16.0);
        double[] atMax = rawForFace(Direction.UP, 14.0 / 16.0, 4.0 / 16.0);
        assertTrue(SensorPanelInteractions.hitsDisplay(Direction.UP, atMin[0], atMin[1], atMin[2]));
        assertTrue(SensorPanelInteractions.hitsDisplay(Direction.UP, atMax[0], atMax[1], atMax[2]));

        double[] belowU = rawForFace(Direction.UP, 2.0 / 16.0 - 0.01, 2.0 / 16.0);
        double[] belowV = rawForFace(Direction.UP, 2.0 / 16.0, 2.0 / 16.0 - 0.01);
        assertFalse(SensorPanelInteractions.hitsDisplay(Direction.UP, belowU[0], belowU[1], belowU[2]));
        assertFalse(SensorPanelInteractions.hitsDisplay(Direction.UP, belowV[0], belowV[1], belowV[2]));
    }

    @Test
    void decimalButtonSteps() {
        assertEquals(-100, delta(Direction.UP, 9.0 / 16.0, 7.0 / 16.0, false));
        assertEquals(100, delta(Direction.UP, 12.0 / 16.0, 7.0 / 16.0, false));
        assertEquals(-10, delta(Direction.UP, 9.0 / 16.0, 10.0 / 16.0, false));
        assertEquals(10, delta(Direction.UP, 12.0 / 16.0, 10.0 / 16.0, false));
        assertEquals(-1, delta(Direction.UP, 9.0 / 16.0, 13.0 / 16.0, false));
        assertEquals(1, delta(Direction.UP, 12.0 / 16.0, 13.0 / 16.0, false));
    }

    @Test
    void hexButtonSteps() {
        assertEquals(-256, delta(Direction.UP, 9.0 / 16.0, 7.0 / 16.0, true));
        assertEquals(256, delta(Direction.UP, 12.0 / 16.0, 7.0 / 16.0, true));
        assertEquals(-16, delta(Direction.UP, 9.0 / 16.0, 10.0 / 16.0, true));
        assertEquals(16, delta(Direction.UP, 12.0 / 16.0, 10.0 / 16.0, true));
        assertEquals(1, delta(Direction.UP, 12.0 / 16.0, 13.0 / 16.0, true));
    }

    @Test
    void buttonsAcrossAllDirections() {
        for (Direction side : Direction.values()) {
            assertEquals(-100, delta(side, 9.0 / 16.0, 7.0 / 16.0, false), "left large on " + side);
            assertEquals(100, delta(side, 12.0 / 16.0, 7.0 / 16.0, false), "right large on " + side);
            assertEquals(-10, delta(side, 9.0 / 16.0, 10.0 / 16.0, false), "left medium on " + side);
            assertEquals(10, delta(side, 12.0 / 16.0, 10.0 / 16.0, false), "right medium on " + side);
            assertEquals(-1, delta(side, 9.0 / 16.0, 13.0 / 16.0, false), "left small on " + side);
            assertEquals(1, delta(side, 12.0 / 16.0, 13.0 / 16.0, false), "right small on " + side);
        }
    }

    @Test
    void buttonExactInclusiveBounds() {
        assertEquals(-100, delta(Direction.UP, 9.0 / 16.0, 6.0 / 16.0, false));
        assertEquals(-100, delta(Direction.UP, 9.0 / 16.0, 8.0 / 16.0, false));
        assertEquals(100, delta(Direction.UP, 14.0 / 16.0, 6.0 / 16.0, false));
        assertEquals(-10, delta(Direction.UP, 9.0 / 16.0, 9.0 / 16.0, false));
        assertEquals(10, delta(Direction.UP, 12.0 / 16.0, 11.0 / 16.0, false));
        assertEquals(-1, delta(Direction.UP, 9.0 / 16.0, 12.0 / 16.0, false));
        assertEquals(1, delta(Direction.UP, 12.0 / 16.0, 14.0 / 16.0, false));
    }

    @Test
    void buttonGapsReturnZero() {
        assertEquals(0, delta(Direction.UP, 11.5 / 16.0, 7.0 / 16.0, false));
        assertEquals(0, delta(Direction.UP, 8.0 / 16.0, 7.0 / 16.0, false));
        assertEquals(0, delta(Direction.UP, 9.0 / 16.0, 8.5 / 16.0, false));
        assertEquals(0, delta(Direction.UP, 0.5, 7.0 / 16.0, false));
    }

    @Test
    void wrenchCenterReturnsClickedFace() {
        assertEquals(Direction.UP, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.5, 0.5, 0.5));
        assertEquals(Direction.NORTH, SensorPanelInteractions.wrenchTarget(Direction.NORTH, 0.5, 0.5, 0.5));
    }

    @Test
    void wrenchEdgesAndCorners() {
        assertEquals(Direction.EAST, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.9, 0.0, 0.5));
        assertEquals(Direction.NORTH, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.5, 0.0, 0.1));
        assertEquals(Direction.SOUTH, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.5, 0.0, 0.9));
        assertEquals(Direction.DOWN, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.1, 0.0, 0.1));
        assertEquals(Direction.DOWN, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.9, 0.0, 0.1));
        assertEquals(Direction.WEST, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.1, 0.0, 0.5));
        assertEquals(Direction.EAST, SensorPanelInteractions.wrenchTarget(Direction.UP, 0.9, 0.0, 0.5));
    }

    @Test
    void rawCoordinatesStayBlockLocal() {
        Vec3 raw = SensorPanelInteractions.rawCoordinates(new BlockHitResult(
            new Vec3(0.5, 1.05, 0.5), Direction.UP, new BlockPos(0, 0, 0), false));
        assertEquals(0.5, raw.x, EPSILON);
        assertEquals(1.05, raw.y, EPSILON);
        assertEquals(0.5, raw.z, EPSILON);
    }

    private static int delta(Direction side, double u, double v, boolean hex) {
        double[] r = rawForFace(side, u, v);
        return SensorPanelInteractions.buttonDelta(side, r[0], r[1], r[2], hex);
    }
}
