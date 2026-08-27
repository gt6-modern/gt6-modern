// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class HandCrankBlockTest {
    @Test
    void hostFaceControlsAllSixPlacementDirections() {
        for (Direction clicked : Direction.values()) {
            assertEquals(clicked.getOpposite(), HandCrankBlock.placementFacing(clicked));
        }
    }
}
