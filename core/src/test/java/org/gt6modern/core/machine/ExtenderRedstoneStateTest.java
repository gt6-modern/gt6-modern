// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ExtenderRedstoneStateTest {
    @Test void frontAndOtherFacesUseSeparateCommittedSamples() {
        var samples = new ExtenderRedstoneState(3, 12, 7);
        assertEquals(12, samples.weakOutput(true));
        assertEquals(3, samples.weakOutput(false));
        assertEquals(7, samples.comparatorInput());
    }

    @Test void signalBoundsAreExact() {
        assertEquals(new ExtenderRedstoneState(0, 0, 0), ExtenderRedstoneState.ZERO);
        assertEquals(15, new ExtenderRedstoneState(15, 15, 15).weakOutput(false));
        assertThrows(IllegalArgumentException.class, () -> new ExtenderRedstoneState(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ExtenderRedstoneState(0, 16, 0));
        assertThrows(IllegalArgumentException.class, () -> new ExtenderRedstoneState(0, 0, 16));
    }
}
