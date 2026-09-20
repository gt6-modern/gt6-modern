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
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropDomainRuleTest {
    @Test
    void candleberryKeepsWaxChanceWhenConstructorDropsNegativeJuice() {
        var berry = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_130"),
            1, Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_candleberry")),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(berry)));
        var match = index.find(StarterRecipeMaps.JUICER, List.of(berry), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(match.isPresent(), "Crops L346 wax-only Juicer recipe is missing");
        var recipe = match.orElseThrow().recipe();
        assertTrue(recipe.fluidOutputs().isEmpty());
        assertEquals(List.of(3000), recipe.outputChances());
        assertEquals(4, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(NamespacedId.parse("gt6modern:form_dust_small"), recipe.itemOutputs().getFirst().itemId());
        assertEquals("\"gt6modern:wax_plant\"", recipe.itemOutputs().getFirst().componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
        var squeezed = index.find(StarterRecipeMaps.SQUEEZER, List.of(berry), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("juice"), 25)), squeezed.fluidOutputs());
        assertEquals(List.of(2000), squeezed.outputChances());
    }
}
