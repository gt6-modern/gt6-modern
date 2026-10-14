// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.attachment.AttachmentSide;
import org.junit.jupiter.api.Test;

class BookshelfStateTest {
    private static final AttachmentSide[] HORIZONTAL = {
        AttachmentSide.NORTH, AttachmentSide.SOUTH, AttachmentSide.WEST, AttachmentSide.EAST
    };

    @Test
    void allTwentyEightSlotsAreReachableFromBothFacesInEveryOrientation() {
        assertEquals(28, BookshelfState.SLOT_COUNT);
        assertEquals(1, BookshelfState.SLOT_LIMIT);
        for (AttachmentSide facing : HORIZONTAL) {
            Set<Integer> visited = new HashSet<>();
            for (int side = 0; side < 2; side++) {
                AttachmentSide hit = side == 0 ? facing : facing.opposite();
                for (int row = 0; row < 2; row++) {
                    for (int column = 0; column < 7; column++) {
                        double u = 1.0 / 16.0 + (6 - column + 0.5) / 8.0;
                        int slot = hit(facing, hit, u, row == 0 ? 0.25 : 0.75);
                        assertEquals(side * 14 + row * 7 + column, slot,
                            facing + " / " + hit + " / row " + row + " / column " + column);
                        assertTrue(visited.add(slot));
                    }
                }
            }
            assertEquals(28, visited.size());
        }
    }

    @Test
    void innerBorderIsInclusiveAndOuterRimIsRejectedOnBothFaces() {
        for (AttachmentSide facing : HORIZONTAL) {
            for (AttachmentSide side : new AttachmentSide[] {facing, facing.opposite()}) {
                int offset = side == facing ? 0 : 14;
                assertEquals(offset + 6, hit(facing, side, 1.0 / 16.0, 1.0 / 16.0));
                assertEquals(offset, hit(facing, side, 15.0 / 16.0, 1.0 / 16.0));
                assertEquals(offset + 13, hit(facing, side, 1.0 / 16.0, 15.0 / 16.0));
                assertEquals(offset + 7, hit(facing, side, 15.0 / 16.0, 15.0 / 16.0));
                for (double rim : new double[] {-1, 0, 1.0 / 16.0 - 1e-6,
                        15.0 / 16.0 + 1e-6, 1, 2}) {
                    assertEquals(-1, hit(facing, side, rim, 0.25));
                    assertEquals(-1, hit(facing, side, 0.25, rim));
                }
            }
        }
    }

    @Test
    void rowAndColumnBoundariesUseSourceFloorAndReversedOrdering() {
        for (AttachmentSide facing : HORIZONTAL) {
            for (AttachmentSide side : new AttachmentSide[] {facing, facing.opposite()}) {
                int offset = side == facing ? 0 : 14;
                assertEquals(offset + 6, hit(facing, side, 0.125, 0.5 - 1e-6));
                assertEquals(offset + 13, hit(facing, side, 0.125, 0.5));
                for (int boundary = 1; boundary < 7; boundary++) {
                    double u = 1.0 / 16.0 + boundary / 8.0;
                    assertEquals(offset + 7 - boundary, hit(facing, side, u - 1e-6, 0.25));
                    assertEquals(offset + 6 - boundary, hit(facing, side, u, 0.25));
                }
            }
        }
    }

    @Test
    void nonShelfFacesAndVerticalFacingHaveNoSlot() {
        for (AttachmentSide facing : HORIZONTAL) {
            for (AttachmentSide side : AttachmentSide.values()) {
                if (side != facing && side != facing.opposite()) {
                    assertEquals(-1, BookshelfState.slotIndex(facing, side, 0.5, 0.5, 0.5));
                }
            }
        }
        for (AttachmentSide facing : new AttachmentSide[] {AttachmentSide.UP, AttachmentSide.DOWN}) {
            for (AttachmentSide side : AttachmentSide.values()) {
                assertEquals(-1, BookshelfState.slotIndex(facing, side, 0.5, 0.5, 0.5));
            }
        }
        assertEquals(-1, hit(AttachmentSide.SOUTH, AttachmentSide.SOUTH, Double.NaN, 0.25));
        assertEquals(-1, hit(AttachmentSide.SOUTH, AttachmentSide.SOUTH, 0.25, Double.NaN));
    }

    @Test
    void buttonPulseLastsExactlyOneHundredTwentyTicks() {
        BookshelfState state = new BookshelfState();
        assertEquals(0, state.countdown());
        assertEquals(0, state.signal());
        assertFalse(state.tick());
        state.button();
        assertEquals(120, state.countdown());
        assertEquals(15, state.signal());
        for (int tick = 1; tick < 120; tick++) {
            assertFalse(state.tick());
            assertEquals(120 - tick, state.countdown());
            assertEquals(15, state.signal());
        }
        assertTrue(state.tick());
        assertEquals(0, state.countdown());
        assertEquals(0, state.signal());
        assertFalse(state.tick());
    }

    @Test
    void anotherButtonClickRestartsThePulse() {
        BookshelfState state = new BookshelfState();
        state.button();
        for (int tick = 0; tick < 70; tick++) state.tick();
        assertEquals(50, state.countdown());
        state.button();
        assertEquals(120, state.countdown());
        assertEquals(15, state.signal());
    }

    @Test
    void latchSurvivesTicksAndToggleTurnsOffAnyActiveSignal() {
        BookshelfState state = new BookshelfState();
        state.toggle();
        assertEquals(-1, state.countdown());
        assertEquals(15, state.signal());
        for (int tick = 0; tick < 200; tick++) assertFalse(state.tick());
        assertEquals(-1, state.countdown());
        state.toggle();
        assertEquals(0, state.countdown());
        state.button();
        state.toggle();
        assertEquals(0, state.countdown());
        state.toggle();
        state.button();
        assertEquals(120, state.countdown());
    }

    @Test
    void restoreRetainsPulseRemainderLatchAndOffState() {
        for (int saved : new int[] {-1, 0, 1, 73, 120}) {
            BookshelfState state = new BookshelfState();
            state.load(saved);
            assertEquals(saved, state.countdown());
            assertEquals(saved == 0 ? 0 : 15, state.signal());
            assertEquals(saved == 1, state.tick());
            assertEquals(saved > 0 ? saved - 1 : saved, state.countdown());
        }
    }

    @Test
    void invalidSavedSignalCannotPartiallyMutateLiveState() {
        BookshelfState state = new BookshelfState();
        state.load(73);
        for (int invalid : new int[] {Integer.MIN_VALUE, -2, 121, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> state.load(invalid));
            assertEquals(73, state.countdown());
        }
    }

    @Test
    void enchantmentPowerUsesSourceNormalAndEnchantedPointsWithoutAMaterialBonus() {
        assertEquals(0, BookshelfState.enchantPower(0, 0));
        assertEquals(1, BookshelfState.enchantPower(12, 0));
        assertEquals(1, BookshelfState.enchantPower(0, 6));
        assertEquals(35.0F / 12.0F, BookshelfState.enchantPower(21, 7));
        assertEquals(56.0F / 12.0F, BookshelfState.enchantPower(0, 28));
        assertThrows(IllegalArgumentException.class, () -> BookshelfState.enchantPower(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> BookshelfState.enchantPower(0, -1));
        assertThrows(IllegalArgumentException.class, () -> BookshelfState.enchantPower(28, 1));
        assertThrows(IllegalArgumentException.class, () -> BookshelfState.enchantPower(Integer.MAX_VALUE, 0));
    }

    private static int hit(AttachmentSide facing, AttachmentSide side, double u, double v) {
        double x = side == AttachmentSide.NORTH ? 1 - u : side == AttachmentSide.SOUTH ? u : 0.5;
        double z = side == AttachmentSide.EAST ? 1 - u : side == AttachmentSide.WEST ? u : 0.5;
        return BookshelfState.slotIndex(facing, side, x, 1 - v, z);
    }
}
