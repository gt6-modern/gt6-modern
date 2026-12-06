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
    void eachFamilyResolvesItsColorVariant() {
        Set<NamespacedId> carriers = new HashSet<>();
        for (int base : new int[] { 32452, 32468, 32484 }) {
            RecipeItemStack stack = LegacyMachineColorRecipeStacks.resolvePanel(base, 5)
                    .orElseThrow(() -> new AssertionError("no carrier for " + base));
            assertEquals(1L, stack.itemCount());
            assertEquals("gt6modern", stack.itemId().namespace());
            assertTrue(stack.tags().isEmpty());
            assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"), "{\"color\":\"5\"}"),
                    stack.components());
            carriers.add(stack.itemId());
        }
        assertEquals(Set.of(NamespacedId.parse("gt6modern:machine/placeable/324522090"),
                NamespacedId.parse("gt6modern:machine/placeable/324682094"),
                NamespacedId.parse("gt6modern:machine/placeable/324842098")), carriers,
                "each base id must resolve its own carrier item");
    }
}
