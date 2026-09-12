// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class AnvilShreddingFamiliesTest {
    @Test void tinRockProducesNineSmallDustsInTheSourceEmptySlotLayout() {
        var recipe = find("rock_gt");
        assertEquals(List.of(NamespacedId.parse("gt6modern:form_dust_small")),
            recipe.itemOutputs().stream().map(RecipeItemStack::itemId).toList());
        assertEquals(9, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(36, recipe.durationTicks());
    }
    @Test void rawTinDoesNotInventAnUnregisteredGenericCarrier() {
        assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("tin"), "ore_raw", 1).isEmpty());
    }
    @Test void rawArsenopyriteUsesItsSignedPrefixCostAndKeepsSixTinyCrushedOutputs() {
        var recipe = find("arsenopyrite", "ore_raw");
        assertEquals(List.of("gt6modern:form_crushed", "gt6modern:form_crushed_tiny"),
            recipe.itemOutputs().stream().map(output -> output.itemId().toString()).toList());
        assertEquals(List.of(1L, 6L), recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
        assertEquals(30, recipe.durationTicks());
    }
    private static UniversalProcessingRecipe find(String form) {
        return find("tin", form);
    }
    private static UniversalProcessingRecipe find(String material, String form) {
        var input = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, 1).orElseThrow();
        var match = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.parse("gt6modern:anvil"),
            List.of(input, RecipeItemStack.emptySlot()), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(match.isPresent(), "Pinned anvil shredding family must match registered input plus empty physical slot: "
            + material + "/" + form);
        assertEquals(1, match.orElseThrow().itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        return match.orElseThrow().recipe();
    }
}
