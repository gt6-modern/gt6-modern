// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import org.gt6modern.core.attachment.AttachmentSide;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompartmentDrawerLayoutTest {
    private static final int[][] LEGACY = {
        {0,1,2,3,4,5},
        {0,1,2,3,4,5},
        {0,1,3,5,4,2},
        {0,1,5,3,2,4},
        {0,1,2,4,3,5},
        {0,1,4,2,5,3}
    };

    @Test
    void nullFacingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CompartmentDrawerLayout.compartment(null, 0.25, 0.25, 0.25));
        assertThrows(IllegalArgumentException.class, () -> CompartmentDrawerLayout.slotCount(null, AttachmentSide.UP, true));
    }

    @Test
    void constantsMatch() {
        assertEquals(4, CompartmentDrawerLayout.COMPARTMENT_COUNT);
        assertEquals(36, CompartmentDrawerLayout.COMPARTMENT_SLOTS);
        assertEquals(144, CompartmentDrawerLayout.SLOT_COUNT);
    }

    @Test
    void clickNorthDistinguishesXFromZ() {
        assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.NORTH, 0.25, 0.25, 0.75));
        assertEquals(2, CompartmentDrawerLayout.compartment(AttachmentSide.NORTH, 0.75, 0.25, 0.25));
    }

    @Test
    void verticalClicksUseSourceXZCoordinatesAndIgnoreY() {
        for (double y : new double[] {-10, 0.25, 0.75, 10}) {
            assertEquals(0, CompartmentDrawerLayout.compartment(AttachmentSide.UP, 0.25, y, 0.25));
            assertEquals(1, CompartmentDrawerLayout.compartment(AttachmentSide.UP, 0.75, y, 0.25));
            assertEquals(2, CompartmentDrawerLayout.compartment(AttachmentSide.UP, 0.25, y, 0.75));
            assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.UP, 0.75, y, 0.75));
            assertEquals(0, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, 0.25, y, 0.75));
            assertEquals(1, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, 0.75, y, 0.75));
            assertEquals(2, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, 0.25, y, 0.25));
            assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, 0.75, y, 0.25));
        }
        assertEquals(0, CompartmentDrawerLayout.compartment(AttachmentSide.UP, -1, 0, -1));
        assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.UP, 2, 0, 2));
        assertEquals(0, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, -1, 0, 2));
        assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.DOWN, 2, 0, -1));
    }

    @Test
    void verticalHalfBoundariesBelongToTheFirstColumnAndRow() {
        for (AttachmentSide facing : new AttachmentSide[] {AttachmentSide.DOWN, AttachmentSide.UP}) {
            assertEquals(0, CompartmentDrawerLayout.compartment(facing, 0.5, 0.8, 0.5));
            assertEquals(1, CompartmentDrawerLayout.compartment(facing, 0.5001, 0.8, 0.5));
            double secondRowZ = facing == AttachmentSide.DOWN ? 0.4999 : 0.5001;
            assertEquals(2, CompartmentDrawerLayout.compartment(facing, 0.5, 0.8, secondRowZ));
            assertEquals(3, CompartmentDrawerLayout.compartment(facing, 0.5001, 0.8, secondRowZ));
        }
    }

    @Test
    void clickCentersAreCompartmentZero() {
        for (AttachmentSide f : AttachmentSide.values()) {
            assertEquals(0, CompartmentDrawerLayout.compartment(f, 0.5, 0.5, 0.5), f.name());
        }
    }

    @Test
    void clickOutOfBoundsClamps() {
        assertEquals(3, CompartmentDrawerLayout.compartment(AttachmentSide.NORTH, -1.0, -1.0, 0.5));
        assertEquals(1, CompartmentDrawerLayout.compartment(AttachmentSide.NORTH, -1.0, 99.0, 0.5));
    }

    @Test
    void slotCountPerFacingAndSide() {
        AttachmentSide[] faces = AttachmentSide.values();
        AttachmentSide[] sides = {AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.NORTH, AttachmentSide.SOUTH, AttachmentSide.WEST, AttachmentSide.EAST};
        for (int f = 0; f < faces.length; f++) {
            for (int s = 0; s < 6; s++) {
                int r = LEGACY[f][s];
                int expected = (r == 3 || r == 5) ? 144 : 72;
                assertEquals(expected, CompartmentDrawerLayout.slotCount(faces[f], sides[s], true), faces[f] + "/" + sides[s]);
            }
        }
    }

    @Test
    void unsidedAlwaysFull() {
        for (AttachmentSide facing : AttachmentSide.values()) {
            assertEquals(144, CompartmentDrawerLayout.slotCount(facing, null, true));
            for (int slot = 0; slot < 144; slot++) {
                assertEquals(slot, CompartmentDrawerLayout.globalSlot(facing, null, true, slot));
                for (AttachmentSide side : AttachmentSide.values()) {
                    assertEquals(144, CompartmentDrawerLayout.slotCount(facing, side, false));
                    assertEquals(slot, CompartmentDrawerLayout.globalSlot(facing, side, false, slot));
                }
            }
        }
    }

    @Test
    void globalSlotMatchesLegacyRows() {
        AttachmentSide[] faces = AttachmentSide.values();
        AttachmentSide[] sides = {AttachmentSide.DOWN, AttachmentSide.UP, AttachmentSide.NORTH, AttachmentSide.SOUTH, AttachmentSide.WEST, AttachmentSide.EAST};
        for (int f = 0; f < faces.length; f++) {
            for (int s = 0; s < 6; s++) {
                int r = LEGACY[f][s];
                int limit = (r == 3 || r == 5) ? 144 : 72;
                for (int v = 0; v < limit; v++) {
                    int actual = CompartmentDrawerLayout.globalSlot(faces[f], sides[s], true, v);
                    int expected = expectedGlobal(r, v);
                    assertEquals(expected, actual, faces[f] + "/" + sides[s] + " view " + v);
                }
            }
        }
    }

    private static int expectedGlobal(int r, int v) {
        if (r == 0) return 72 + v;
        if (r == 1) return v;
        if (r == 2) return (v < 36) ? v : v + 36;
        if (r == 3) return v;
        if (r == 4) return (v < 36) ? 36 + v : v + 72;
        return v;
    }

    @Test
    void globalSlotRejectsOutOfBounds() {
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.globalSlot(AttachmentSide.NORTH, AttachmentSide.DOWN, true, 72));
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.globalSlot(AttachmentSide.NORTH, AttachmentSide.DOWN, true, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.globalSlot(AttachmentSide.NORTH, AttachmentSide.NORTH, true, 144));
    }

    @Test
    void compartmentSlotMapsDisjointBlocks() {
        List<Integer> seen = new java.util.ArrayList<>();
        for (int c = 0; c < 4; c++) {
            for (int l = 0; l < 36; l++) {
                int g = CompartmentDrawerLayout.compartmentSlot(c, l);
                assertEquals(c * 36 + l, g);
                assertFalse(seen.contains(g));
                seen.add(g);
            }
        }
        assertEquals(144, seen.size());
        for (int g = 0; g < 144; g++) assertTrue(seen.contains(g));
    }

    @Test
    void compartmentSlotRejectsInvalid() {
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.compartmentSlot(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.compartmentSlot(4, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.compartmentSlot(0, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> CompartmentDrawerLayout.compartmentSlot(0, 36));
    }
}
