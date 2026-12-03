// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Direct invariant coverage for {@link EnergyConductionResult}'s compact constructor, which only
 * appears as a return type in other tests. Pins the non-negative guard and the null-output
 * normalisation.
 */
class EnergyConductionResultTest {
    @Test
    void validValuesAreRetained() {
        EnergyConductionResult result = new EnergyConductionResult(5, Optional.empty(), false, 3);
        assertEquals(5, result.transferredPackets());
        assertEquals(Optional.empty(), result.output());
        assertFalse(result.overloaded());
        assertEquals(3, result.packetsThisTick());
    }

    @Test
    void negativeTransferredPacketsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new EnergyConductionResult(-1, Optional.empty(), false, 0));
    }

    @Test
    void negativePacketsThisTickRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new EnergyConductionResult(0, Optional.empty(), false, -1));
    }

    @Test
    void nullOutputNormalisesToEmpty() {
        EnergyConductionResult result = new EnergyConductionResult(0, null, true, 0);
        assertEquals(Optional.empty(), result.output());
        assertTrue(result.overloaded());
    }
}
