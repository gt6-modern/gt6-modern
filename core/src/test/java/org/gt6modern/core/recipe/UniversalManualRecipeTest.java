// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalManualRecipeTest {
    @Test
    void manualLegacyVoltageLimitDoesNotInventAnEnergyFamily() {
        var item = new RecipeItemStack(NamespacedId.parse("minecraft:gravel"), 2,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/manual"),
            StarterRecipeMaps.MORTAR, List.of(new RecipeIngredient(new RecipeItemSelector.Item(item.itemId(), Map.of()), 2)),
            List.of(item), null, List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 32), 0, RecipeFlags.LEGACY_DEFAULTS);
        var index = new UniversalRecipeIndex(List.of(recipe));
        assertTrue(index.findManual(StarterRecipeMaps.MORTAR, List.of(item), List.of(), 32).isPresent());
        assertFalse(index.findManual(StarterRecipeMaps.MORTAR, List.of(item), List.of(), 31).isPresent());
    }
}
