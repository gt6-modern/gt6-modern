// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class LegacyColoredRecipeStacksTest {
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");

    @Test
    void resolvesOnlyRegisteredStatefulFullAndSlabCarriers() {
        Set<String> full = Set.of("asphalt", "glass", "glass_glow", "cfoam", "cfoam_fresh",
            "concrete", "concrete_reinforced");
        for (String path : full) {
            var stack = LegacyColoredRecipeStacks.resolveBlock(path, 7).orElseThrow();
            assertEquals(NamespacedId.parse("gt6modern:" + path), stack.itemId());
            assertEquals("{\"color\":\"7\"}", stack.components().get(BLOCK_STATE));
        }
        for (String path : Set.of("asphalt", "glass", "glass_glow", "cfoam", "concrete",
                "concrete_reinforced")) {
            assertEquals(NamespacedId.parse("gt6modern:" + path + "_slab"),
                LegacyColoredRecipeStacks.resolveSlab(path, 15).orElseThrow().itemId());
        }
    }

    @Test
    void failsClosedForUnregisteredStateOrInvalidColor() {
        assertTrue(LegacyColoredRecipeStacks.resolveBlock("unknown", 0).isEmpty());
        assertTrue(LegacyColoredRecipeStacks.resolveBlock("asphalt", -1).isEmpty());
        assertTrue(LegacyColoredRecipeStacks.resolveBlock("asphalt", 16).isEmpty());
        assertTrue(LegacyColoredRecipeStacks.resolveSlab("unknown", 7).isEmpty());
        assertTrue(LegacyColoredRecipeStacks.resolveSlab("cfoam_fresh", 7).isEmpty());
    }
}
