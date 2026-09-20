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

class MaterialTransformationFamiliesTest {
    @Test void neodymiumPolarizerPreservesOneIngotAndItsSourcePowerAndTime() {
        assertPolarized("neodymium", "neodymium_magnetic", "ingot", 128, 144);
    }
    @Test void ironPolarizerUsesActualPrefixFractionAndExcludesDust() {
        assertPolarized("iron", "iron_magnetic", "nugget", 16, 16);
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        assertTrue(index.find(RecipeMapId.gt6Modern("polarizer"), List.of(stack("iron", "dust")), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty(), "Source Nor DUST_BASED excludes dust despite its known material amount");
    }
    private static void assertPolarized(String input, String output, String form, long power, long ticks) {
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var match = index.find(RecipeMapId.gt6Modern("polarizer"), List.of(stack(input, form)), List.of(),
            StarterEnergyTypes.ELECTRICITY, power);
        assertTrue(match.isPresent(), "Source material handler must polarize actual " + input + " " + form);
        var recipe = match.orElseThrow().recipe();
        assertEquals(ticks, recipe.durationTicks());
        assertEquals(power, recipe.energy().unitsPerTick());
        assertEquals(NamespacedId.parse("gt6modern:form_" + form), recipe.itemOutputs().getFirst().itemId());
        assertEquals("\"gt6modern:" + output + "\"", recipe.itemOutputs().getFirst().components().get(NamespacedId.parse("gt6modern:material_id")));
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
    }
    private static RecipeItemStack stack(String material, String form) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
