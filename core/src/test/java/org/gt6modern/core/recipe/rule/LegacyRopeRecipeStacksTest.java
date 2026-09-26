// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import org.gt6modern.core.machine.LegacyRopeRecipeStacks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyRopeRecipeStacksTest {
    @Test
    void resolvesOnlyTheFivePinnedPlaceableRopeCarriers() {
        List<Integer> ids = List.of(32011, 32012, 32108, 32014, 32112);
        assertEquals(ids, LegacyRopeRecipeStacks.legacyIds());
        for (int legacyId : ids) {
            var stack = LegacyRopeRecipeStacks.resolve(legacyId).orElseThrow();
            assertEquals("gt6modern:machine/placeable/" + legacyId, stack.itemId().toString());
            assertEquals(1, stack.itemCount());
            assertTrue(stack.tags().isEmpty());
            assertTrue(stack.components().isEmpty());
            assertTrue(stack.materialForm().isEmpty());
        }
        assertTrue(LegacyRopeRecipeStacks.resolve(32013).isEmpty());
        assertTrue(LegacyRopeRecipeStacks.resolve(1000).isEmpty());
    }
}