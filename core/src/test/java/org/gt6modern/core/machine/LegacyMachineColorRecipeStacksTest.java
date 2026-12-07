// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link LegacyMachineColorRecipeStacks} (zero test references): the finite
 * sixteen-color legacy decorative panel projection. */
class LegacyMachineColorRecipeStacksTest {
    @Test
    void nonFamilyBaseIdsResolveToEmpty() {
        assertEquals(Optional.empty(), LegacyMachineColorRecipeStacks.resolvePanel(32453, 0));
        assertEquals(Optional.empty(), LegacyMachineColorRecipeStacks.resolvePanel(32451, 0));
        assertEquals(Optional.empty(), LegacyMachineColorRecipeStacks.resolvePanel(0, 0));
    }

    @Test
    void outOfRangeColorsResolveToEmpty() {
        for (int base : new int[] { 32452, 32468, 32484 }) {
            assertEquals(Optional.empty(), LegacyMachineColorRecipeStacks.resolvePanel(base, -1));
            assertEquals(Optional.empty(), LegacyMachineColorRecipeStacks.resolvePanel(base, 16));
        }
    }

    @Test
    void eachFamilyResolvesAllSixteenColorVariants() {
        Map<Integer, String> expectedCarriers = Map.of(
                32452, "gt6modern:machine/placeable/324522090",
                32468, "gt6modern:machine/placeable/324682094",
                32484, "gt6modern:machine/placeable/324842098");
        for (var entry : expectedCarriers.entrySet()) {
            for (int color = 0; color < 16; color++) {
                String where = "base " + entry.getKey() + " color " + color;
                RecipeItemStack stack = LegacyMachineColorRecipeStacks.resolvePanel(entry.getKey(), color)
                        .orElseThrow(() -> new AssertionError("no carrier for " + where));
                assertEquals(NamespacedId.parse(entry.getValue()), stack.itemId(),
                        "each base id must resolve its own carrier item, not a sibling's: " + where);
                assertEquals(1L, stack.itemCount(), where);
                assertEquals("gt6modern", stack.itemId().namespace(), where);
                assertTrue(stack.tags().isEmpty(), where);
                assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"),
                        "{\"color\":\"" + color + "\"}"), stack.components(), where);
                assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"),
                        "{\"color\":\"" + color + "\"}"),
                        stack.componentPatch().added(),
                        "the color must be published through the component patch: " + where);
                assertTrue(stack.componentPatch().removed().isEmpty(), where);
            }
        }
    }
}
