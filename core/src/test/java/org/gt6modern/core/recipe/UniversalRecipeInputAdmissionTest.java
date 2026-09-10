// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeInputAdmissionTest {
    @Test
    void firstIngredientMayEnterBeforeOtherAnvilInputsExist() {
        var stick = new RecipeItemStack(NamespacedId.parse("minecraft:stick"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/admission"),
            StarterRecipeMaps.MORTAR, List.of(
                new RecipeIngredient(new RecipeItemSelector.Item(stick.itemId(), Map.of()), 0),
                new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:gravel"), Map.of()), 2)),
            List.of(stick), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0, RecipeFlags.LEGACY_DEFAULTS);
        var index = new UniversalRecipeIndex(List.of(recipe));
        assertTrue(index.containsInput(StarterRecipeMaps.MORTAR, stick));
        assertFalse(index.find(StarterRecipeMaps.MORTAR, List.of(stick), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isPresent());
        assertFalse(index.containsInput(StarterRecipeMaps.CRUSHER, stick));
    }

    @Test
    void genericAndManualAdmissionRejectSpecializedEnergyProfiles() {
        var input = new RecipeItemStack(NamespacedId.parse("minecraft:stick"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/fusion_profile"),
            StarterRecipeMaps.FUSION,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), Map.of()), 1)),
            List.of(input), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 1024,
            RecipeFlags.LEGACY_DEFAULTS, 0,
            new RecipeEnergyProfile(Optional.of(new RecipeEnergyProfile.Production(
                StarterEnergyTypes.ELECTRICITY, 8192)), true));
        var index = new UniversalRecipeIndex(List.of(recipe));

        assertFalse(index.containsInput(StarterRecipeMaps.FUSION, input));
        assertTrue(index.findMachineDriven(StarterRecipeMaps.FUSION, 0,
            List.of(input), List.of(), 8192).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.FUSION, 0, List.of(input), List.of(),
            StarterEnergyTypes.ELECTRICITY, 8192).isEmpty());
        assertTrue(index.findManual(StarterRecipeMaps.FUSION,
            List.of(input), List.of(), 8192).isEmpty());
    }
}
