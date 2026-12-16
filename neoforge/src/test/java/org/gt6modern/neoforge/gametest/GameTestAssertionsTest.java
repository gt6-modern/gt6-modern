// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.gametest.framework.GameTestAssertException;
import org.junit.jupiter.api.Test;

class GameTestAssertionsTest {
    @Test
    void presentValueIsReturnedUnchanged() {
        assertEquals("value", GameTestAssertions.present(Optional.of("value"), "thing"));
    }

    @Test
    void absentValueFailsTheTestInsteadOfEscapingAsNoSuchElementException() {
        GameTestAssertException failure = assertThrows(
            GameTestAssertException.class,
            () -> GameTestAssertions.present(Optional.empty(), "sensor reading")
        );
        assertTrue(failure.getMessage().contains("sensor reading is absent"), failure.getMessage());
    }
}
