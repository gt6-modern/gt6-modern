// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for the catalog energy-side mask decoder and the legacy facing rotation. */
class MachineEnergySidesTest {
    /** Verbatim legacy CS.FACING_ROTATIONS: row = facing, column = absolute side, value = relative. */
    private static final int[][] ROT = {
        {0, 1, 2, 3, 4, 5},
        {0, 1, 2, 3, 4, 5},
        {0, 1, 3, 5, 4, 2},
        {0, 1, 5, 3, 2, 4},
        {0, 1, 2, 4, 3, 5},
        {0, 1, 4, 2, 5, 3}
    };

    @Test
    void blankMaskMeansAllSides() {
        assertEquals(MachineEnergySides.ALL_SIDES, MachineEnergySides.parseLegacyMask(null));
        assertEquals(MachineEnergySides.ALL_SIDES, MachineEnergySides.parseLegacyMask(""));
        assertEquals(MachineEnergySides.ALL_SIDES, MachineEnergySides.parseLegacyMask("   "));
    }

    @Test
    void numericMaskIsParsedAsIs() {
        assertEquals(63, MachineEnergySides.parseLegacyMask("63"));
        assertEquals(0, MachineEnergySides.parseLegacyMask("0"));
    }

    @Test
    void everySbitTokenAndAliasMapsToItsBit() {
        // table-driven over the production switch; SBIT_E is covered explicitly.
        assertEquals(1, MachineEnergySides.parseLegacyMask("SBIT_D"));
        assertEquals(2, MachineEnergySides.parseLegacyMask("SBIT_U"));
        assertEquals(4, MachineEnergySides.parseLegacyMask("SBIT_L"));
        assertEquals(4, MachineEnergySides.parseLegacyMask("SBIT_N"));
        assertEquals(8, MachineEnergySides.parseLegacyMask("SBIT_F"));
        assertEquals(8, MachineEnergySides.parseLegacyMask("SBIT_S"));
        assertEquals(16, MachineEnergySides.parseLegacyMask("SBIT_R"));
        assertEquals(16, MachineEnergySides.parseLegacyMask("SBIT_W"));
        assertEquals(32, MachineEnergySides.parseLegacyMask("SBIT_B"));
        assertEquals(32, MachineEnergySides.parseLegacyMask("SBIT_E"));
        assertEquals(64, MachineEnergySides.parseLegacyMask("SBIT_A"));
        assertEquals(64, MachineEnergySides.parseLegacyMask("SBIT_I"));
        assertEquals(4 | 16, MachineEnergySides.parseLegacyMask("SBIT_L|SBIT_R"));
        assertEquals(8 | 32, MachineEnergySides.parseLegacyMask(" SBIT_F | SBIT_B "));
    }

    @Test
    void tokensAreCaseInsensitive() {
        assertEquals(32, MachineEnergySides.parseLegacyMask("sbit_b"));
        assertEquals(2, MachineEnergySides.parseLegacyMask("Sbit_u"));
    }

    @Test
    void unknownTokenIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> MachineEnergySides.parseLegacyMask("SBIT_Z"));
    }

    @Test
    void allSidesMaskAllowsEveryFacingAndSide() {
        for (int facing = 0; facing < 6; facing++) {
            for (int side = 0; side < 6; side++) {
                assertTrue(MachineEnergySides.sideAllowed(MachineEnergySides.ALL_SIDES, facing, side),
                        "facing " + facing + " side " + side);
            }
        }
    }

    @Test
    void facingRotationMatchesLegacyMatrixExactly() {
        // Every (facing, side, bit) is asserted against the verbatim matrix, not just a
        // permutation count: a reordering of any non-identity row must fail here.
        for (int facing = 0; facing < 6; facing++) {
            for (int side = 0; side < 6; side++) {
                int relative = ROT[facing][side];
                for (int bit = 0; bit < 6; bit++) {
                    String where = "facing=" + facing + " side=" + side + " bit=" + bit;
                    if (bit == relative) {
                        assertTrue(MachineEnergySides.sideAllowed(1 << bit, facing, side), where);
                    } else {
                        assertFalse(MachineEnergySides.sideAllowed(1 << bit, facing, side), where);
                    }
                }
            }
        }
    }
}
