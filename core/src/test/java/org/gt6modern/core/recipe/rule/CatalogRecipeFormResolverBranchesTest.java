// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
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
        var expected = new java.util.LinkedHashMap<String, String>();
        expected.put("pipe_tiny", "gt6modern:transport/fluid_pipe/26100");
        expected.put("pipe_small", "gt6modern:transport/fluid_pipe/26101");
        expected.put("pipe_medium", "gt6modern:transport/fluid_pipe/26102");
        expected.put("pipe_large", "gt6modern:transport/fluid_pipe/26103");
        expected.put("pipe_huge", "gt6modern:transport/fluid_pipe/26104");
        expected.put("pipe_quadruple", "gt6modern:transport/fluid_pipe/26105");
        expected.put("pipe_nonuple", "gt6modern:transport/fluid_pipe/26106");
        for (var entry : expected.entrySet()) {
            var stack = CatalogRecipeFormResolver.resolve(COPPER, entry.getKey(), 2).orElseThrow();
            assertEquals(NamespacedId.parse(entry.getValue()), stack.itemId(), entry.getKey());
            assertEquals(2L, stack.itemCount(), entry.getKey());
        }
    }

    @Test
    void inputSelectorCarriesTheRequestedMaterialAndForm() {
        var selector = CatalogRecipeFormResolver.resolveInputSelector(COPPER, "ingot", 2).orElseThrow();
        assertInstanceOf(RecipeItemSelector.Material.class, selector);
        var variant = ((RecipeItemSelector.Material) selector).variant();
        assertEquals(COPPER, variant.material().id());
        assertEquals("gt6modern:ingot", variant.form().id().value().toString());
    }

    @Test
    void inputSelectorUsesTheMaterialFormWhenTheStarterFormSupportsIt() {
        var selector = CatalogRecipeFormResolver.resolveInputSelector(COPPER, "ingot", 2).orElseThrow();
        assertInstanceOf(RecipeItemSelector.Material.class, selector,
                "a supported starter form resolves to a material selector, not an item stack");
    }
}
