// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class AnvilSourceFamiliesTest {
    @Test
    void singleInputAnvilKeepsEmptyPhysicalSlotAndChancedScrap() {
        var recipe = find("anvil", List.of(stack("copper", "ingot_double", 1), RecipeItemStack.emptySlot()));
        assertEquals(List.of("gt6modern:form_plate", "gt6modern:form_scrap_gt"),
            recipe.itemOutputs().stream().map(output -> output.itemId().toString()).toList());
        assertEquals(List.of(1L, 9L), recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
        assertEquals(List.of(10000, 9000), recipe.outputChances());
    }

    @Test
    void smallBendingPreservesTwoFoilsAndFourScraps() {
        var recipe = find("anvil_bend_small", List.of(stack("copper", "plate", 1), RecipeItemStack.emptySlot()));
        assertEquals(List.of("gt6modern:form_foil", "gt6modern:form_scrap_gt"),
            recipe.itemOutputs().stream().map(output -> output.itemId().toString()).toList());
        assertEquals(List.of(2L, 4L), recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
        assertEquals(List.of(10000, 9000), recipe.outputChances());
    }

    @Test
    void largeBendingCurvesOnePlateWithoutScrap() {
        var recipe = find("anvil_bend_big", List.of(stack("copper", "plate", 1), RecipeItemStack.emptySlot()));
        assertEquals(1, recipe.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:form_plate_curved"), recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
    }

    @Test
    void twoSeparateRingStacksConsumeFourRingsForOneChain() {
        var recipe = find("anvil", List.of(stack("copper", "ring", 2), stack("copper", "ring", 2)));
        assertEquals(NamespacedId.parse("gt6modern:form_chain"), recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
    }

    private static UniversalProcessingRecipe find(String map, List<RecipeItemStack> inputs) {
        var found = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(
            RecipeMapId.parse("gt6modern:" + map), inputs, List.of(), StarterEnergyTypes.KINETIC_PUSH, 64);
        assertTrue(found.isPresent(), "Pinned source anvil family must match actual material slots: " + map);
        long expected = inputs.stream().mapToLong(RecipeItemStack::itemCount).sum();
        assertEquals(expected, found.orElseThrow().itemAllocations().stream()
            .mapToLong(RecipeItemAllocation::consumedCount).sum());
        return found.orElseThrow().recipe();
    }

    private static RecipeItemStack stack(String material, String form, int count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
