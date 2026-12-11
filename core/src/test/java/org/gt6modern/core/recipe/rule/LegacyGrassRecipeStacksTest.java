// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link LegacyGrassRecipeStacks} (zero test references): the finite recipe
 * projection of the six source-visible GT6 grass metadata states. */
class LegacyGrassRecipeStacksTest {
    private static final NamespacedId GRASS = NamespacedId.parse("gt6modern:grass");
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");

    @Test
    void eachVariantResolvesToGrassCarryingItsBlockState() {
        for (int variant = 0; variant <= 5; variant++) {
            RecipeItemStack stack = LegacyGrassRecipeStacks.resolve(variant).orElseThrow();
            assertEquals(GRASS, stack.itemId());
            assertEquals(1L, stack.itemCount());
            assertEquals(
                Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}"),
                stack.components());
            assertEquals(Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}"),
                stack.componentPatch().added(),
                "the recipe projection must publish the variant through the component patch");
            assertTrue(stack.componentPatch().removed().isEmpty(),
                "the projection removes no default component");
            assertTrue(stack.tags().isEmpty());
            assertTrue(stack.materialForm().isEmpty());
        }
    }

    @Test
    void distinctVariantsCarryDistinctBlockStates() {
        String first = LegacyGrassRecipeStacks.resolve(0).orElseThrow().components().get(BLOCK_STATE);
        String last = LegacyGrassRecipeStacks.resolve(5).orElseThrow().components().get(BLOCK_STATE);
        assertEquals("{\"variant\":\"0\"}", first);
        assertEquals("{\"variant\":\"5\"}", last);
    }

    @Test
    void outOfRangeVariantsResolveToEmpty() {
        assertEquals(Optional.empty(), LegacyGrassRecipeStacks.resolve(-1));
        assertEquals(Optional.empty(), LegacyGrassRecipeStacks.resolve(6));
    }
}
