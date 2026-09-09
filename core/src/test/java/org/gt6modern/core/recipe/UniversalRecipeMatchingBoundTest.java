// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeMatchingBoundTest {
    @Test
    void hallDeficientMachineInventoryDoesNotEnumeratePermutations() {
        var tag = NamespacedId.parse("c:fruit");
        var apple = new RecipeItemStack(NamespacedId.parse("minecraft:apple"), 1,
            Set.of(tag), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var flint = new RecipeItemStack(NamespacedId.parse("minecraft:flint"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var inputs = Collections.nCopies(12,
            new RecipeIngredient(new RecipeItemSelector.Tag(tag, Map.of()), 1));
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/hall"),
            StarterRecipeMaps.CRUSHER, inputs, List.of(flint), List.of(10000), List.of(),
            List.of(), 1, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1),
            0, RecipeFlags.LEGACY_DEFAULTS);
        var inventory = new ArrayList<>(Collections.nCopies(11, apple));
        inventory.add(flint);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () ->
            assertTrue(UniversalRecipeMatcher.match(recipe, inventory, List.of()).isEmpty()));
    }
}
