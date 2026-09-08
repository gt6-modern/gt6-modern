// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalEmptySlotRecipeTest {
    @Test
    void singleInputAnvilRequiresASeparatePhysicalEmptySlot() {
        var item = new RecipeItemStack(NamespacedId.parse("minecraft:iron_ingot"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/empty_slot"),
            RecipeMapId.parse("gt6modern:anvil"), List.of(new RecipeIngredient(new RecipeItemSelector.Item(item.itemId(), Map.of()), 1),
                new RecipeIngredient(new RecipeItemSelector.EmptySlot(), 0)),
            List.of(item), null, List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0, RecipeFlags.LEGACY_DEFAULTS);
        var match = UniversalRecipeMatcher.match(recipe, List.of(item, RecipeItemStack.emptySlot()), List.of());
        assertTrue(match.isPresent());
        assertEquals(0, match.orElseThrow().itemAllocations().get(1).consumedCount());
        assertFalse(UniversalRecipeMatcher.match(recipe, List.of(item, item), List.of()).isPresent());
        assertFalse(UniversalRecipeMatcher.match(recipe, List.of(item), List.of()).isPresent());
    }
}
