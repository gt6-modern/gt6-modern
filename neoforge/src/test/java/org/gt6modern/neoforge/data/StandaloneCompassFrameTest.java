// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class StandaloneCompassFrameTest {
    @Test
    void normalAndReversedCompassReadActualYawInTheSourceFrameOrder() {
        assertEquals(8, StandaloneCompassFrame.frame(11000, 0, 0, 0, null, null, 0));
        assertEquals(12, StandaloneCompassFrame.frame(11000, 90, 0, 0, null, null, 0));
        assertEquals(4, StandaloneCompassFrame.frame(11001, 90, 0, 0, null, null, 0));
    }

    @Test
    void missingDeathTargetSpinsAndDistantTargetUsesItsCoordinates() {
        assertEquals(7, StandaloneCompassFrame.frame(11004, 0, 10, 10, null, null, 23));
        assertEquals(4, StandaloneCompassFrame.frame(11002, 0, 0.5, 0.5, 1000, 0, 0));
    }
}
