// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.WoodBeamFireproofingRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class WoodBeamFireproofingConsumptionTest {
    private static final RecipeMapId LAMINATOR = RecipeMapId.gt6Modern("laminator");
    private static final RecipeMapId BATH = RecipeMapId.gt6Modern("bath");

    @Test
    void plateAndFoilRoutesCoverEveryOwnedBeamSpeciesAndPreserveVariant() {
        var recipes = WoodBeamFireproofingRuleDefinitions.all();
        assertEquals(42, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(LAMINATOR)).count(),
            "Woods53-58 and66-71: 21 canonical beam identities for each wax form");

        var index = new UniversalRecipeIndex(recipes);
        var beam = palette("beam_2", 2, 1);
        var expected = palette("beam_2_fireproof", 2, 1);
        for (var wax : List.of(form("plate", "wax_refractory", 6), form("foil", "wax_refractory", 24))) {
            var match = index.findMachineDriven(LAMINATOR, 0, List.of(wax, beam), List.of(), 16);
            assertTrue(match.isPresent(), "Rubber beam fireproofing must accept the exact source wax amount");
            assertEquals(List.of(expected), match.orElseThrow().recipe().itemOutputs());
            assertEquals(List.of(new RecipeItemAllocation(0, 0, wax.itemCount()), new RecipeItemAllocation(1, 1, 1)),
                match.orElseThrow().itemAllocations());
            assertEquals(192, match.orElseThrow().recipe().durationTicks());
        }
        assertTrue(index.findMachineDriven(LAMINATOR, 0,
            List.of(form("plate", "wax_refractory", 5), beam), List.of(), 16).isEmpty());
    }

    @Test
    void longFireResistanceBathCoversCanonicalBeamSpeciesWithoutElectricity() {
        var recipes = WoodBeamFireproofingRuleDefinitions.all();
        assertEquals(21, recipes.stream().filter(recipe -> recipe.recipeMapId().equals(BATH)).count(),
            "Woods77-82: variants0-3 for beam1/2/3/A/B and only BlueSpruce0 for beamC");

        var input = palette("beam_a", 3, 1);
        var fluid = new FluidVolume(FluidId.parse("gt6modern:potion_fireresistance_long"), 100);
        var match = new UniversalRecipeIndex(recipes).findMachineDriven(BATH, 0, List.of(input), List.of(fluid), 0);
        assertTrue(match.isPresent(), "BeamA variant3 must retain the exact 100 mB source bath");
        assertEquals(List.of(palette("beam_a_fireproof", 3, 1)), match.orElseThrow().recipe().itemOutputs());
        assertEquals(List.of(new RecipeItemAllocation(0, 0, 1)), match.orElseThrow().itemAllocations());
        assertEquals(List.of(fluid), match.orElseThrow().consumedFluids());
        assertEquals(192, match.orElseThrow().recipe().durationTicks());
        assertEquals(0, match.orElseThrow().recipe().energy().unitsPerTick());
    }

    private static RecipeItemStack form(String form, String material, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack palette(String item, int variant, long count) {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + item), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
