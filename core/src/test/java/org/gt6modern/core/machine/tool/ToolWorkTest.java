// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ToolWorkTest {
    @Test void sourceBarrelWorkIsNotRawDurability() {
        assertEquals(100, ToolWork.toolDamage(10_000, 100));
    }
    @Test void electricDrillingUsesItsBehaviorDamageRatio() {
        assertEquals(10, ToolWork.toolDamage(1_000, 100));
    }
    @Test void subUnitToolActionsRoundUpRatherThanBecomingFree() {
        assertEquals(1, ToolWork.toolDamage(1, 100));
    }
    @Test void chiselUsesItsOwnBehaviorDamageInsteadOfHammerDamage() {
        assertEquals(5, ToolWork.toolDamage(2_000, 25));
    }
}
