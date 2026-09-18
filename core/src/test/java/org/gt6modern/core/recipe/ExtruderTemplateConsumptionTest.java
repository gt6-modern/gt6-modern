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

class ExtruderTemplateConsumptionTest {
    @Test
    void actualBlackstoneModuleAndPlateMouldGenerateWithoutConsumingEitherTemplate() {
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var module = item("standalone_multi_item_random_tools_6002");
        var mould = item("standalone_multi_item_technological_10001");
        var recipeMap = RecipeMapId.parse("gt6modern:extruder");
        var found = index.find(recipeMap, List.of(module, mould), List.of(), StarterEnergyTypes.HEAT, 16);
        assertTrue(found.isPresent(), "Pinned Extruder44 two-template Blackstone plate recipe must exist");
        assertEquals(0, found.orElseThrow().itemAllocations().stream()
            .mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertEquals(2, found.orElseThrow().itemAllocations().stream()
            .map(RecipeItemAllocation::slotIndex).distinct().count());
        var recipe = found.orElseThrow().recipe();
        assertEquals(64, recipe.durationTicks());
        assertEquals(16, recipe.energy().unitsPerTick());
        var output = recipe.itemOutputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), output.itemId());
        assertEquals(1, output.itemCount());
        assertEquals("\"gt6modern:blackstone\"", output.componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
        assertTrue(index.find(recipeMap, List.of(module), List.of(), StarterEnergyTypes.HEAT, 16).isEmpty());
        assertTrue(index.find(recipeMap, List.of(mould), List.of(), StarterEnergyTypes.HEAT, 16).isEmpty());
    }

    private static RecipeItemStack item(String path) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + path), 1, Set.of(), Map.of(),
            new RecipeComponentPatch(Map.of(), Set.of()), Optional.empty());
    }
}
