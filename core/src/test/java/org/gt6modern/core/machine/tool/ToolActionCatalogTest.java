// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolActionCatalogTest {
    @Test void scissorsUsesTheActualKnifeBehavior() {
        assertEquals(Map.of("knife", 100L), ToolActionCatalog.actions("scissors"));
    }
    @Test void chainsawOverrideDoesNotInheritAxeAction() {
        assertEquals(Map.of("saw", 200L), ToolActionCatalog.actions("chainsaw_lv"));
    }
    @Test void pocketModeInheritsOnlyItsSourceBehavior() {
        assertEquals(Map.of("saw", 100L), ToolActionCatalog.actions("pocket_saw"));
        assertTrue(ToolActionCatalog.actions("pocket_multitool").isEmpty());
        assertTrue(ToolActionCatalog.actions("butcheryknife").isEmpty());
    }
    @Test void universalSpadeKeepsActionSpecificDamageRatios() {
        assertEquals(Map.of("crowbar", 200L, "shovel", 100L), ToolActionCatalog.actions("universalspade"));
    }
}
