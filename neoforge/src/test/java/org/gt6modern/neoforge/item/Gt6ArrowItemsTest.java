// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Registration-path checks for the GT arrow items (GAP-3 launch entries). */
public class Gt6ArrowItemsTest {
    @Test
    public void threeArrowItemsAreRegistered() {
        assertEquals(
            Set.of("wooden_arrow", "plastic_arrow", "potion_arrow"),
            Gt6ArrowItems.ALL.keySet().stream()
                .map(id -> id.path())
                .collect(Collectors.toSet()));
    }

    @Test
    public void allArrowItemsUseTheModernNamespace() {
        assertTrue(Gt6ArrowItems.ALL.keySet().stream()
            .allMatch(id -> "gt6modern".equals(id.namespace())));
    }
}
