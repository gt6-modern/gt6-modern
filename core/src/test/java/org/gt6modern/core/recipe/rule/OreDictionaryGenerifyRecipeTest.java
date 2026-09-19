// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryGenerifyRecipeTest {
    private static final NamespacedId CUSTOM_DATA = NamespacedId.parse("minecraft:custom_data");
    private static final NamespacedId SOURCE_MODE = NamespacedId.parse("example:source_mode");
    private static final NamespacedId TARGET_MODE = NamespacedId.parse("example:target_mode");

    @Test
    void projectsExactConcreteStacksIntoTheLegacyGenerifierShape() {
        var sourcePatch = new RecipeComponentPatch(
            Map.of(CUSTOM_DATA, "{\"legacy\":7}", SOURCE_MODE, "\"strict\""), Set.of());
        var source = stack("example:source", 3,
            Map.of(CUSTOM_DATA, "{\"legacy\":7}", SOURCE_MODE, "\"strict\""), sourcePatch);
        var targetPatch = new RecipeComponentPatch(
            Map.of(TARGET_MODE, "\"finished\""), Set.of(NamespacedId.parse("example:old_mode")));
        var target = stack("example:target", 2,
            Map.of(TARGET_MODE, "\"finished\""), targetPatch);

        var recipe = OreDictionaryGenerifyRecipe.project(
            source, target, 184, "mod:白/generify", StarterEnergyTypes.ELECTRICITY).orElseThrow();

        assertEquals("gt6modern:oredict/generify/184/6d6f643ae799bd2f67656e6572696679",
            recipe.id().toString());
        assertEquals(RecipeMapId.gt6Modern("generifier"), recipe.recipeMapId());
        assertEquals(1, recipe.itemInputs().size());
        assertEquals(3, recipe.itemInputs().getFirst().itemCount());
        var selector = (RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector();
        assertEquals(source.itemId(), selector.itemId());
        assertEquals(Map.of(SOURCE_MODE, "\"strict\""), selector.components());
        assertEquals(Optional.of("{\"legacy\":7}"), selector.legacyNbt());
        assertEquals(java.util.List.of(target), recipe.itemOutputs());
        assertEquals(java.util.List.of(10_000), recipe.outputChances());
        assertTrue(recipe.fluidInputs().isEmpty());
        assertTrue(recipe.fluidOutputs().isEmpty());
        assertEquals(1, recipe.durationTicks());
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
        assertEquals(0, recipe.energy().unitsPerTick());
        assertEquals(0, recipe.specialValue());
        assertEquals(0, recipe.selector());
        assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags());
    }

    @Test
    void keepsModernInputIdentityStrictWhenLegacyNbtIsAbsent() {
        var source = stack("example:component_source", 4,
            Map.of(SOURCE_MODE, "\"blue\""),
            new RecipeComponentPatch(Map.of(SOURCE_MODE, "\"blue\""), Set.of()));
        var target = stack("example:component_target", 5,
            Map.of(TARGET_MODE, "\"red\""),
            new RecipeComponentPatch(Map.of(TARGET_MODE, "\"red\""), Set.of()));

        var recipe = OreDictionaryGenerifyRecipe.project(
            source, target, 185, "plain", StarterEnergyTypes.KINETIC_PUSH).orElseThrow();
        var selector = (RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector();

        assertEquals(source.components(), selector.components());
        assertTrue(selector.legacyNbt().isEmpty());
        assertFalse(recipe.flags().noNBTChecks());
        assertEquals(target, recipe.itemOutputs().getFirst());
        assertEquals(5, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(target.componentPatch(), recipe.itemOutputs().getFirst().componentPatch());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, recipe.energy().energyType());
    }

    @Test
    void nonexistentOrInvalidInputsFailClosed() {
        var source = stack("example:source", 1, Map.of(), RecipeComponentPatch.EMPTY);
        var target = stack("example:target", 1, Map.of(), RecipeComponentPatch.EMPTY);
        var air = stack("minecraft:air", 1, Map.of(), RecipeComponentPatch.EMPTY);

        assertTrue(OreDictionaryGenerifyRecipe.project(
            null, target, 184, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            source, null, 184, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            RecipeItemStack.emptySlot(), target, 184, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            air, target, 184, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            source, air, 184, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            source, target, 0, "event", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            source, target, 184, " ", StarterEnergyTypes.ELECTRICITY).isEmpty());
        assertTrue(OreDictionaryGenerifyRecipe.project(
            source, target, 184, "event", null).isEmpty());
    }

    private static RecipeItemStack stack(String id, long count,
            Map<NamespacedId, String> components, RecipeComponentPatch patch) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), components, patch, Optional.empty());
    }
}
