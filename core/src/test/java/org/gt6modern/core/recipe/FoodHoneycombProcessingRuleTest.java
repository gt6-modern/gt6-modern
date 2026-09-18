// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodHoneycombProcessingRuleTest {
    @Test
    void honeycombKeepsThreeHoneyExtractionRoutesAndMortarWax() {
        // Food264-267: the three powered extraction maps emit Honey90 mB and
        // WaxBee dust; the Mortar emits the same solid without fluid.
        var comb = item("example:honeycomb", "materialHoneycomb");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(comb)));
        for (var map : List.of(StarterRecipeMaps.CENTRIFUGE, StarterRecipeMaps.SQUEEZER,
                StarterRecipeMaps.JUICER, StarterRecipeMaps.MORTAR)) {
            var energy = map.equals(StarterRecipeMaps.CENTRIFUGE)
                ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, List.of(comb), List.of(), energy, 16).orElseThrow().recipe();
            assertWax(recipe.itemOutputs().getFirst());
            assertEquals(64, recipe.durationTicks());
            if (map.equals(StarterRecipeMaps.MORTAR)) assertTrue(recipe.fluidOutputs().isEmpty());
            else assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("for_honey"), 90)), recipe.fluidOutputs());
        }
    }

    @Test
    void waxcombKeepsFourWaxOnlyRoutes() {
        // Food271-274: no machine branch may invent Honey for a wax comb.
        var comb = item("example:waxcomb", "materialWaxcomb");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(comb)));
        for (var map : List.of(StarterRecipeMaps.CENTRIFUGE, StarterRecipeMaps.SQUEEZER,
                StarterRecipeMaps.JUICER, StarterRecipeMaps.MORTAR)) {
            var energy = map.equals(StarterRecipeMaps.CENTRIFUGE)
                ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, List.of(comb), List.of(), energy, 16).orElseThrow().recipe();
            assertWax(recipe.itemOutputs().getFirst());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertEquals(64, recipe.durationTicks());
        }
    }

    private static void assertWax(RecipeItemStack output) {
        assertEquals(NamespacedId.parse("gt6modern:form_dust"), output.itemId());
        assertEquals(1, output.itemCount());
        assertEquals("\"gt6modern:wax_bee\"", output.componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
    }

    private static RecipeItemStack item(String id, String sourceName) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            Set.of(FoodCropRuleCatalog.tag(sourceName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
