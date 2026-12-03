// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for the catalog energy-side mask decoder and the legacy facing rotation. */
class MachineEnergySidesTest {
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
    void sbitTokensAndAliasesMapToBitsCaseInsensitively() {
        assertEquals(1, MachineEnergySides.parseLegacyMask("SBIT_D"));
        assertEquals(2, MachineEnergySides.parseLegacyMask("SBIT_U"));
        assertEquals(4, MachineEnergySides.parseLegacyMask("SBIT_L"));
        assertEquals(4, MachineEnergySides.parseLegacyMask("SBIT_N"));
        assertEquals(8, MachineEnergySides.parseLegacyMask("SBIT_F"));
        assertEquals(8, MachineEnergySides.parseLegacyMask("SBIT_S"));
        assertEquals(16, MachineEnergySides.parseLegacyMask("SBIT_R"));
        assertEquals(16, MachineEnergySides.parseLegacyMask("SBIT_W"));
        assertEquals(32, MachineEnergySides.parseLegacyMask("SBIT_B"));
        assertEquals(32, MachineEnergySides.parseLegacyMask("sbit_b"));
        assertEquals(64, MachineEnergySides.parseLegacyMask("SBIT_A"));
        assertEquals(64, MachineEnergySides.parseLegacyMask("SBIT_I"));
        assertEquals(4 | 16, MachineEnergySides.parseLegacyMask("SBIT_L|SBIT_R"));
        assertEquals(8 | 32, MachineEnergySides.parseLegacyMask(" SBIT_F | SBIT_B "));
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
    void singleBitMaskMatchesExactlyOneSidePerFacing() {
        // FACING_ROTATIONS must be a permutation per row: for each facing and each relative
        // bit, exactly one absolute side ordinal resolves to it.
        for (int facing = 0; facing < 6; facing++) {
            for (int bit = 0; bit < 6; bit++) {
                int mask = 1 << bit;
                int matches = 0;
                int matchedSide = -1;
                for (int side = 0; side < 6; side++) {
                    if (MachineEnergySides.sideAllowed(mask, facing, side)) {
                        matches++;
                        matchedSide = side;
                    }
                }
                assertEquals(1, matches, "facing " + facing + " bit " + bit);
                assertTrue(matchedSide >= 0);
            }
        }
    }

    @Test
    void identityFacingMapsSideOrdinalDirectlyToBit() {
        // facing 0 (down) is the identity row {0,1,2,3,4,5}: side ordinal == relative bit.
        for (int side = 0; side < 6; side++) {
            assertTrue(MachineEnergySides.sideAllowed(1 << side, 0, side), "side " + side);
            assertTrue(!MachineEnergySides.sideAllowed(1 << ((side + 1) % 6), 0, side),
                    "side " + side + " must not match the next bit");
        }
    }
}
