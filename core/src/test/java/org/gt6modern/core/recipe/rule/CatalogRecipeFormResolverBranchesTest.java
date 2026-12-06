// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for the {@link CatalogRecipeFormResolver} branches the existing two tests do not
 * reach: the argument guards, the native glass-pane mapping, the seven fluid-pipe targets and the
 * input-selector shape. */
class CatalogRecipeFormResolverBranchesTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final MaterialId GLASS = MaterialId.gt6Modern("glass");

    @Test
    void nonPositiveCountAndNullArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> CatalogRecipeFormResolver.resolve(COPPER, "ingot", 0));
        assertThrows(IllegalArgumentException.class,
                () -> CatalogRecipeFormResolver.resolve(COPPER, "ingot", -1));
        assertThrows(IllegalArgumentException.class,
                () -> CatalogRecipeFormResolver.resolveInputSelector(COPPER, "ingot", 0));
        assertThrows(NullPointerException.class,
                () -> CatalogRecipeFormResolver.resolve(null, "ingot", 1));
        assertThrows(NullPointerException.class,
                () -> CatalogRecipeFormResolver.resolve(COPPER, null, 1));
        assertThrows(NullPointerException.class,
                () -> CatalogRecipeFormResolver.resolveInputSelector(null, "ingot", 1));
        assertThrows(NullPointerException.class,
                () -> CatalogRecipeFormResolver.resolveInputSelector(COPPER, null, 1));
    }

    @Test
    void glassPlatesMapToTheNativePane() {
        for (String form : new String[] { "plate", "plate_gem" }) {
            var stack = CatalogRecipeFormResolver.resolve(GLASS, form, 3).orElseThrow();
            assertEquals(NamespacedId.parse("minecraft:glass_pane"), stack.itemId(), form);
            assertEquals(3L, stack.itemCount(), form);
            assertTrue(stack.components().isEmpty(), form);
        }
    }

    @Test
    void fluidPipeFormsMapToTheirNativeTransportTargets() {
        for (String form : new String[] { "pipe_tiny", "pipe_small", "pipe_medium", "pipe_large",
                "pipe_huge", "pipe_quadruple", "pipe_nonuple" }) {
            var stack = CatalogRecipeFormResolver.resolve(COPPER, form, 1).orElseThrow();
            assertEquals("gt6modern", stack.itemId().namespace(), form);
            assertTrue(stack.itemId().path().startsWith("transport/fluid_pipe/"),
                    form + " -> " + stack.itemId());
            assertTrue(stack.components().isEmpty(), form);
        }
    }

    @Test
    void inputSelectorUsesTheMaterialFormWhenTheStarterFormSupportsIt() {
        var selector = CatalogRecipeFormResolver.resolveInputSelector(COPPER, "ingot", 2).orElseThrow();
        assertInstanceOf(RecipeItemSelector.Material.class, selector,
                "a supported starter form resolves to a material selector, not an item stack");
    }
}
