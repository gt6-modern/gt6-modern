// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class WelderSourceFamiliesTest {
    @Test void sourceSelectorTwoWeldsTwoCopperIngotsWithoutAConsumableTagItem() {
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var inputs = List.of(copper("ingot", 2));
        var match = index.find(StarterRecipeMaps.WELDER, 2, inputs, List.of(), EnergyTypeId.gt6Modern("light"), 16);
        assertTrue(match.isPresent(), "Handlers334 selector2 must weld actual copper ingot2 using LU16");
        var recipe = match.orElseThrow().recipe();
        assertEquals(32, recipe.durationTicks());
        assertEquals(1, recipe.itemInputs().size(), "ST.tag(2) is a selector, not a physical catalyst slot");
        assertEquals(NamespacedId.parse("gt6modern:form_ingot_double"), recipe.itemOutputs().getFirst().itemId());
        assertEquals(2, match.get().itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertTrue(index.find(StarterRecipeMaps.WELDER, 0, inputs, List.of(), EnergyTypeId.gt6Modern("light"), 16).isEmpty());
    }

    @Test void sourceMachineCasingRequiresBothPlateAndLongRodSlots() {
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var inputs = List.of(copper("plate", 6), copper("stick_long", 2));
        var match = index.find(StarterRecipeMaps.WELDER, 0, inputs, List.of(), EnergyTypeId.gt6Modern("light"), 16);
        assertTrue(match.isPresent(), "Handlers361 actual plate6 and longrod2 must weld a source machine casing");
        assertEquals(128, match.orElseThrow().recipe().durationTicks());
        assertEquals(NamespacedId.parse("gt6modern:form_casing_machine"), match.get().recipe().itemOutputs().getFirst().itemId());
        assertEquals(8, match.get().itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertTrue(index.find(StarterRecipeMaps.WELDER, 0, List.of(copper("plate", 6)), List.of(), EnergyTypeId.gt6Modern("light"), 16).isEmpty());
    }

    private static RecipeItemStack copper(String form, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:copper\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
