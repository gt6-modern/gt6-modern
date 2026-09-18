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
import org.gt6modern.core.recipe.rule.ExtruderRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class ExtruderDomainConsumptionTest {
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("extruder");

    // Catches a missing module domain, accidental catalyst consumption and dust-as-output aliases.
    @Test void stoneModuleAndPlateShapePlanWithoutConsumingEitherTemplate() {
        var index = new UniversalRecipeIndex(ExtruderRuleDefinitions.all());
        var inputs = List.of(item("gt6modern:standalone_multi_item_random_tools_6000", 1),
            item("gt6modern:standalone_multi_item_technological_10001", 1));
        var match = index.findMachineDriven(MAP, 0, inputs, List.of(), 16);
        assertTrue(match.isPresent(), "MT Stone module + plate shape must have an executable source recipe");
        var recipe = match.orElseThrow().recipe();
        var config = new BasicProcessingConfig(MAP, StarterEnergyTypes.HEAT, 8, 16, 32,
            10000, 1, false, false);
        var plan = UniversalProcessingPlanner.planMachineDriven(config, recipe, inputs, List.of(), 1,
            bound -> 0).orElseThrow();
        assertEquals(List.of(new RecipeItemAllocation(0, 0, 0), new RecipeItemAllocation(1, 1, 0)),
            plan.itemAllocations());
        assertEquals(64, plan.work().durationTicks());
        assertEquals(16, plan.work().energyUnitsPerTick());
        assertEquals(1, plan.pendingItems().size());
        var output = plan.pendingItems().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), output.itemId());
        assertEquals(1, output.itemCount());
        assertEquals("\"gt6modern:stone\"", output.components().get(NamespacedId.parse("gt6modern:material_id")));
        // Recipe942-945 derives this from the legacy inputs, not its field initializer.
        assertEquals(new RecipeFlags(false, true, true), recipe.flags());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(inputs.getFirst()), List.of(), 16).isEmpty());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(inputs.getLast()), List.of(), 16).isEmpty());
    }

    // The source explicitly excludes generic, non-food-grade Wax from pill manufacture.
    @Test void foodGradeWaxMakesOnePillAndGenericWaxCannotEnterThatRecipe() {
        var index = new UniversalRecipeIndex(ExtruderRuleDefinitions.all());
        var mould = item("gt6modern:standalone_multi_item_technological_10024", 1);
        var match = index.findMachineDriven(MAP, 0, List.of(form("wax_plant", "dust", 1), mould), List.of(), 16);
        assertTrue(match.isPresent(), "Extruder210 must consume plant wax for an empty pill");
        assertEquals("gt6modern:standalone_multi_item_food_31000", match.orElseThrow().recipe().itemOutputs().getFirst().itemId().toString());
        assertEquals(List.of(new RecipeItemAllocation(0, 0, 1), new RecipeItemAllocation(1, 1, 0)),
            match.orElseThrow().itemAllocations());
        assertEquals(64, match.orElseThrow().recipe().durationTicks());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(form("wax", "dust", 1), mould), List.of(), 16).isEmpty());
        var wrongIdentity = form("wax_plant", "dust", 1);
        assertTrue(index.findMachineDriven(MAP, 0, List.of(new RecipeItemStack(wrongIdentity.itemId(), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()), mould), List.of(), 16).isEmpty());
    }

    // Three units of plastic means 12 quarter-unit foils, not three arbitrary items.
    @Test void plasticCanisterRequiresTheWholeThreeUnitBatch() {
        var index = new UniversalRecipeIndex(ExtruderRuleDefinitions.all());
        var mould = item("gt6modern:standalone_multi_item_technological_10005", 1);
        var match = index.findMachineDriven(MAP, 0, List.of(form("plastic", "foil", 12), mould), List.of(), 16);
        assertTrue(match.isPresent(), "Extruder265 must accept three material units of plastic");
        assertEquals("gt6modern:machine/fluid_tank/32715", match.orElseThrow().recipe().itemOutputs().getFirst().itemId().toString());
        assertEquals(12, match.orElseThrow().itemAllocations().getFirst().consumedCount());
        assertEquals(192, match.orElseThrow().recipe().durationTicks());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(form("plastic", "foil", 11), mould), List.of(), 16).isEmpty());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(form("plastic", "dust_div72", 64), mould), List.of(), 16).isEmpty());
    }

    // LoaderUnificationTargets1303/1304 makes both glass plate forms the native pane.
    @Test void nativeGlassPaneCanMakeABottleButCannotExtrudeIntoItself() {
        var index = new UniversalRecipeIndex(ExtruderRuleDefinitions.all());
        var pane = item("minecraft:glass_pane", 1);
        var bottleShape = item("gt6modern:standalone_multi_item_technological_10024", 1);
        var plateShape = item("gt6modern:standalone_multi_item_technological_10001", 1);
        var match = index.findMachineDriven(MAP, 0, List.of(pane, bottleShape), List.of(), 16);
        assertTrue(match.isPresent(), "Native glass plate/pane remains a legal source prefix input");
        assertEquals("minecraft:glass_bottle", match.orElseThrow().recipe().itemOutputs().getFirst().itemId().toString());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(pane, plateShape), List.of(), 16).isEmpty());
        var fromDust = index.findMachineDriven(MAP, 0, List.of(form("glass", "dust", 1), plateShape), List.of(), 16);
        assertTrue(fromDust.isPresent());
        assertEquals("minecraft:glass_pane", fromDust.orElseThrow().recipe().itemOutputs().getFirst().itemId().toString());
    }

    // Pinned zirconium factory: melt2128K, density6.506, env293K => floor216 ticks.
    @Test void zirconiumRodUsesSourceThermalWeightDurationAndOnlyTheOrdinaryShape() {
        var index = new UniversalRecipeIndex(ExtruderRuleDefinitions.all());
        var inputs = List.of(form("zirconium", "ingot", 1), item("gt6modern:standalone_multi_item_technological_10005", 1));
        var match = index.findMachineDriven(MAP, 0, inputs, List.of(), 96);
        assertTrue(match.isPresent(), "Extruder292 zirconium rod source row must execute");
        assertEquals("gt6modern:machine/nuclear_reactor/9201", match.orElseThrow().recipe().itemOutputs().getFirst().itemId().toString());
        assertEquals(216, match.orElseThrow().recipe().durationTicks());
        assertEquals(96, match.orElseThrow().recipe().energy().unitsPerTick());
        assertTrue(index.findMachineDriven(MAP, 0, inputs, List.of(), 95).isEmpty());
        assertTrue(index.findMachineDriven(MAP, 0, List.of(inputs.getFirst(),
            item("gt6modern:standalone_multi_item_technological_10205", 1)), List.of(), 96).isEmpty());
    }

    private static RecipeItemStack form(String material, String path, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
