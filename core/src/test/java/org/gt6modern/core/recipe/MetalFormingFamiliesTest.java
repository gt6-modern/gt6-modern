// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MetalFormingFamiliesTest {
    @Test void wiremillMakesTwoCopperWiresFromOneIngot() {
        var recipe = find("wiremill", "ingot", StarterEnergyTypes.KINETIC_ROTATION);
        // Loader_MultiTileEntities:1918 and MultiTileEntityWireElectric:72 set this native target.
        assertEquals(NamespacedId.parse("gt6modern:transport/electric_wire/28350"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(2, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
    }
    @Test void rollBenderMakesTwoRingsFromOneRodInFourTicks() {
        var recipe = find("roll_bender", "stick", StarterEnergyTypes.KINETIC_ROTATION);
        output(recipe, "ring", 2, 4);
    }
    @Test void clusterMillMakesFourFoilsFromOnePlate() {
        var recipe = find("cluster_mill", "plate", StarterEnergyTypes.KINETIC_ROTATION);
        output(recipe, "foil", 4, 16);
    }
    @Test void rollFormerMakesFourRailsFromOnePlate() {
        var recipe = find("roll_former", "plate", StarterEnergyTypes.KINETIC_ROTATION);
        output(recipe, "rail_gt", 4, 16);
    }
    @Test void latheRetainsTheHalfUnitPulverizedRemainder() {
        var recipe = find("lathe", "ingot", StarterEnergyTypes.KINETIC_ROTATION);
        output(recipe, "stick", 1, 16);
        assertEquals(List.of("gt6modern:form_stick", "gt6modern:form_dust_small"),
            recipe.itemOutputs().stream().map(stack -> stack.itemId().toString()).toList());
        assertEquals(2, recipe.itemOutputs().get(1).itemCount());
        assertEquals(List.of(10000, 10000), recipe.outputChances());
    }
    @Test void sharpeningKeepsTheSourceSeventyFivePercentResidue() {
        var recipe = find("sharpening", "ingot", StarterEnergyTypes.KINETIC_PUSH);
        output(recipe, "stick", 1, 256);
        assertEquals(NamespacedId.parse("gt6modern:form_dust_small"), recipe.itemOutputs().get(1).itemId());
        assertEquals(2, recipe.itemOutputs().get(1).itemCount());
        assertEquals(List.of(10000, 7500), recipe.outputChances());
    }

    private static void output(UniversalProcessingRecipe recipe, String form, long count, long ticks) {
        assertEquals(NamespacedId.parse("gt6modern:form_" + form), recipe.itemOutputs().getFirst().itemId());
        assertEquals(count, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(ticks, recipe.durationTicks());
    }
    private static UniversalProcessingRecipe find(String map, String form, EnergyTypeId energy) {
        var component = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:copper\"");
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), 1,
            Set.of(), component, new RecipeComponentPatch(component, Set.of()), Optional.empty());
        var match = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(
            RecipeMapId.parse("gt6modern:" + map), List.of(stack), List.of(), energy, 16);
        assertTrue(match.isPresent(), "Pinned forming family must match a real copper input: " + map);
        assertEquals(1, match.orElseThrow().itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        return match.orElseThrow().recipe();
    }
}
