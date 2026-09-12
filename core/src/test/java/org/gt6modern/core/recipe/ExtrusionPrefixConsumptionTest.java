// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.UniversalProcessingPlanner;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.ExtrusionPrefixRuleDefinitions;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class ExtrusionPrefixConsumptionTest {
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("extruder");

    // Missing prefix handlers must prevent a real machine plan, not merely change a table count.
    @Test void copperUsesEitherMouldAtLowHeatWithoutConsumingIt() {
        var index = index("copper");
        for (int mould : List.of(10001, 10201)) {
            var inputs = List.of(form("copper", "ingot", 1), mould(mould));
            var found = index.findMachineDriven(MAP, 0, inputs, List.of(), 16);
            assertTrue(found.isPresent(), "Copper ingot to plate must execute through both source moulds");
            var recipe = found.orElseThrow().recipe();
            var config = new BasicProcessingConfig(MAP, StarterEnergyTypes.HEAT, 8, 16, 32, 10000, 1, false, false);
            var plan = UniversalProcessingPlanner.planMachineDriven(config, recipe, inputs, List.of(), 1, bound -> 0).orElseThrow();
            assertEquals(List.of(new RecipeItemAllocation(0, 0, 1), new RecipeItemAllocation(1, 1, 0)), plan.itemAllocations());
            assertEquals(List.of(form("copper", "plate", 1)), plan.pendingItems());
            assertEquals(64, plan.work().durationTicks());
            assertEquals(16, plan.work().energyUnitsPerTick());
            assertTrue(index.findMachineDriven(MAP, 0, List.of(inputs.getFirst()), List.of(), 16).isEmpty());
        }
        assertTrue(index.findMachineDriven(MAP, 0, List.of(form("copper", "ingot", 1), mould(10006)), List.of(), 16).isEmpty());
    }

    // MT463: W melt3695K, density19.25; PrefixForging55 uses environment293, divisor75*96.
    @Test void tungstenRequiresNormalMouldAndItsSourceForgingWork() {
        var index = index("tungsten");
        var inputs = List.of(form("tungsten", "ingot", 1), mould(10001));
        var found = index.findMachineDriven(MAP, 0, inputs, List.of(), 96);
        assertTrue(found.isPresent(), "Tungsten normal extrusion must be executable");
        assertEquals(1011, found.orElseThrow().recipe().durationTicks());
        assertEquals(96, found.orElseThrow().recipe().energy().unitsPerTick());
        assertEquals(List.of(form("tungsten", "plate", 1)), found.orElseThrow().recipe().itemOutputs());
        assertTrue(index.findMachineDriven(MAP, 0, inputs, List.of(), 95).isEmpty());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(inputs.getFirst(), mould(10201)), List.of(), 96).isEmpty());
    }

    // One 9U block makes 72 eighth-unit bolts in two output slots; duration remains 9*64.
    @Test void plasticBlockSplitsItsSeventyTwoBoltsIntoTwoSourceOutputs() {
        var found = index("plastic").findMachineDriven(MAP, 0,
            List.of(form("plastic", "block_solid", 1), mould(10203)), List.of(), 16);
        assertTrue(found.isPresent(), "The >64 source branch must emit both output slots");
        var recipe = found.orElseThrow().recipe();
        assertEquals(List.of(form("plastic", "bolt", 64), form("plastic", "bolt", 8)), recipe.itemOutputs());
        assertEquals(List.of(10000, 10000), recipe.outputChances());
        assertEquals(576, recipe.durationTicks());
        assertEquals(new RecipeFlags(false, true, true), recipe.flags());
    }

    // Foil's extra NOT-SMITHABLE gate is distinct from the simple/normal extrusion gate.
    @Test void nonSmithablePlasticMakesFoilButSmithableCopperDoesNot() {
        var found = index("plastic").findMachineDriven(MAP, 0,
            List.of(form("plastic", "ingot", 1), mould(10229)), List.of(), 16);
        assertTrue(found.isPresent(), "Non-smithable source foil handler must execute");
        assertEquals(List.of(form("plastic", "foil", 4)), found.orElseThrow().recipe().itemOutputs());
        assertTrue(index("copper").findMachineDriven(MAP, 0,
            List.of(form("copper", "ingot", 1), mould(10029)), List.of(), 16).isEmpty());
        assertTrue(index("plastic").findMachineDriven(MAP, 0,
            List.of(form("plastic", "dust_div72", 64), mould(10214)), List.of(), 16).isEmpty());
    }

    private static UniversalRecipeIndex index(String material) {
        var profile = RuleMaterialProfiles.require(MaterialId.gt6Modern(material));
        return new UniversalRecipeIndex(ExtrusionPrefixRuleDefinitions.all().stream()
            .map(source -> source.template().expand(profile, CatalogRecipeFormResolver::resolve, RuleMaterialProfiles::require))
            .flatMap(Optional::stream).toList());
    }

    private static RecipeItemStack form(String material, String path, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack mould(int id) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + id),
            1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
