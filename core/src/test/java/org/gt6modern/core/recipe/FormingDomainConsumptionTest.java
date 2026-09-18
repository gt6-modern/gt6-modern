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

/** Behavioral regression: omitted forming rules leave a real machine input unmatched. */
class FormingDomainConsumptionTest {
    @Test
    void copperIngotRollsIntoOneCopperPlateThroughTheProductionRecipeIndex() {
        // Pinned 3703e403: Loader_Recipes_Handlers.java L264/L276, ingot 1 -> plate 1.
        // Both branches require 16 power; easy-workable only changes duration.
        // This is the exact immutable domain snapshot registered with the production
        // universal manager. Profiles are real catalog evaluation, not fixture values.
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var material = NamespacedId.parse("gt6modern:material_id");
        var components = Map.of(material, "\"gt6modern:copper\"");
        var input = new RecipeItemStack(NamespacedId.parse("gt6modern:form_ingot"), 1,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
        var matched = index.find(StarterRecipeMaps.ROLLING_MILL, List.of(input), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16);

        assertTrue(matched.isPresent(), "Copper ingot must match the pinned rolling-mill rule");
        var match = matched.orElseThrow();
        var recipe = match.recipe();
        assertEquals(1, recipe.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), recipe.itemOutputs().getFirst().itemId());
        assertEquals("\"gt6modern:copper\"", recipe.itemOutputs().getFirst().componentPatch().added().get(material));
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(1, match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
    }
}
