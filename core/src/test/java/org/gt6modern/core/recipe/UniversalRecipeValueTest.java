// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeValueTest {
    private static final NamespacedId ITEM = NamespacedId.parse("minecraft:apple");
    private static final NamespacedId NAME = NamespacedId.parse("minecraft:custom_name");

    @Test
    void selectorAndItemSnapshotsCannotChangeAfterAllocation() {
        var values = new HashMap<NamespacedId, String>();
        values.put(NAME, "\"original\"");
        var tags = new HashSet<NamespacedId>();
        tags.add(NamespacedId.parse("c:fruits"));
        var selector = new RecipeItemSelector.Item(ITEM, values);
        var stack = new RecipeItemStack(ITEM, 1, tags, values,
            new RecipeComponentPatch(values, Set.of()), Optional.empty());
        values.put(NAME, "\"changed\"");
        tags.clear();
        assertEquals("\"original\"", stack.components().get(NAME));
        assertEquals("\"original\"", selector.components().get(NAME));
        assertEquals(1, stack.tags().size());
        assertThrows(UnsupportedOperationException.class, () -> stack.components().clear());
    }

    @Test
    void malformedItemComponentPatchAndCatalystReturnAreRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeComponentPatch(Map.of(NAME, "\"x\""), Set.of(NAME)));
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeIngredient(new RecipeItemSelector.Item(ITEM, Map.of()), -1));
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeIngredient(new RecipeItemSelector.Item(ITEM, Map.of()), 0, true));
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeItemStack(ITEM, 0, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()));
    }

    @Test
    void recipeCopiesInputListAndRejectsMissingOutputsAndBadChanceCount() {
        var inputs = new ArrayList<RecipeIngredient>();
        inputs.add(new RecipeIngredient(new RecipeItemSelector.Item(ITEM, Map.of()), 1));
        var output = new RecipeItemStack(ITEM, 1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var recipe = recipe(inputs, List.of(output), List.of(10000));
        inputs.clear();
        assertEquals(1, recipe.itemInputs().size());
        assertThrows(IllegalArgumentException.class,
            () -> recipe(recipe.itemInputs(), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> recipe(recipe.itemInputs(), List.of(output), List.of()));
    }

    @Test
    void energyProfileKeepsStartupValueSingleOwnedAndRejectsInvalidProduction() {
        assertEquals(RecipeEnergyProfile.STANDARD,
            recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(ITEM, Map.of()), 1)),
                List.of(new RecipeItemStack(ITEM, 1, Set.of(), Map.of(),
                    RecipeComponentPatch.EMPTY, Optional.empty())), List.of(10000)).energyProfile());
        assertThrows(IllegalArgumentException.class, () ->
            new RecipeEnergyProfile.Production(StarterEnergyTypes.ELECTRICITY, 0));

        var input = new RecipeIngredient(new RecipeItemSelector.Item(ITEM, Map.of()), 1);
        var output = new RecipeItemStack(ITEM, 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f08/missing_startup"), StarterRecipeMaps.FUSION,
            List.of(input), List.of(output), List.of(10000), List.of(), List.of(), 1,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
            RecipeFlags.LEGACY_DEFAULTS, 1,
            new RecipeEnergyProfile(Optional.of(new RecipeEnergyProfile.Production(
                StarterEnergyTypes.ELECTRICITY, 8192)), true)));
    }

    private static UniversalProcessingRecipe recipe(List<RecipeIngredient> inputs,
            List<RecipeItemStack> outputs, List<Integer> chances) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/value"),
            StarterRecipeMaps.CRUSHER, inputs, outputs, chances, List.of(), List.of(), 1,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1), 0, RecipeFlags.LEGACY_DEFAULTS);
    }
}
