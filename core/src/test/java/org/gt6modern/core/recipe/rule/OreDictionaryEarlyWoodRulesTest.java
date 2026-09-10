// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryEarlyWoodRulesTest {
    @Test
    void saplingAndRubberListenersDescribeEverySourceCallBeforeSharedLogHandling() {
        var fixture = fixture(true, false, false);
        fixture.registry.register("sapling/oak", "treeSapling", stack("minecraft:oak_sapling"));
        fixture.registry.register("rubber/log", "logRubber", stack("example:rubber_log"));

        assertEquals(List.of(171), fixture.sawing.stream()
            .map(OreDictionaryEarlyWoodRules.Sawing::sourceLine).toList());
        var saw = fixture.sawing.getFirst();
        assertEquals(16, saw.energyPerTick());
        assertEquals(16, saw.durationTicks());
        assertEquals(1, saw.lubricantAmount());
        assertEquals("gt6modern:form_stick", saw.outputs().getFirst().itemId().toString());
        assertEquals("\"gt6modern:wood\"", saw.outputs().getFirst().components()
            .get(NamespacedId.parse("gt6modern:material_id")));

        assertEquals(List.of(174), fixture.extractor.stream()
            .map(OreDictionaryEarlyWoodRules.Extractor::sourceLine).toList());
        assertEquals("gt6modern:form_dust_small", fixture.extractor.getFirst().output().itemId().toString());
        assertEquals(2, fixture.extractor.getFirst().output().itemCount());
        assertEquals(List.of(175), fixture.pulverizing.stream()
            .map(OreDictionaryEarlyWoodRules.Pulverizing::sourceLine).toList());
        assertEquals(33, fixture.pulverizing.getFirst().secondaryChance());
        assertFalse(fixture.pulverizing.getFirst().overwrite());
        assertEquals("gt6modern:form_dust", fixture.pulverizing.getFirst().primary().itemId().toString());
        assertEquals(6, fixture.pulverizing.getFirst().primary().itemCount());

        var sourceLines = fixture.emissions.stream()
            .map(OreDictionaryEarlyWoodRules.Emission::sourceLine).toList();
        assertEquals(List.of(177, 185, 186, 189, 189, 190, 191, 199, 199, 204, 205), sourceLines);
        var squeeze = fixture.emissions.getFirst().recipe();
        assertEquals(RecipeMapId.gt6Modern("squeezer"), squeeze.recipeMapId());
        assertEquals(List.of(5000), squeeze.outputChances());
        assertEquals(200, squeeze.fluidOutputs().getFirst().amountMb());
        assertEquals("gt6modern:resin_rubber", squeeze.fluidOutputs().getFirst().fluidId().toString());
    }

    @Test
    void optionalRubberResinFluidDropsOnlyTheSqueezerCall() {
        var fixture = fixture(false, false, false);
        fixture.registry.register("rubber/log", "logRubber", stack("example:rubber_log"));
        assertEquals(1, fixture.extractor.size());
        assertEquals(1, fixture.pulverizing.size());
        assertTrue(fixture.emissions.stream().noneMatch(emission -> emission.sourceLine() == 177));
        assertTrue(fixture.emissions.stream().anyMatch(emission -> emission.sourceLine() == 205));
    }

    @Test
    void gtLogAndIgnoredItemGuardsPreserveTheirExactSourceOrder() {
        var gtLog = fixture(true, true, false);
        gtLog.registry.register("gt/log", "logWood", stack("gt6modern:log1"));
        assertEquals(List.of(180), gtLog.removeSmelting.stream()
            .map(OreDictionaryEarlyWoodRules.RemoveSmelting::sourceLine).toList());
        assertTrue(gtLog.emissions.isEmpty(), "Log1 returns only after the charcoal-smelting removal");

        var ignored = fixture(true, false, true);
        ignored.registry.register("ignored/log", "logWood", stack("example:ignored_log"));
        assertEquals(List.of(185, 186, 189, 189, 190, 191), ignored.emissions.stream()
            .map(OreDictionaryEarlyWoodRules.Emission::sourceLine).toList());
        assertTrue(ignored.emissions.stream().noneMatch(emission -> emission.sourceLine() >= 199));
    }

    @Test
    void woodAndRubberLogsRetainMaterialSpecificBeamLatheAndCokeOutputs() {
        var fixture = fixture(true, false, false);
        fixture.registry.register("wood/log", "logWood", stack("example:wood_log"));
        fixture.registry.register("rubber/log", "logRubber", stack("example:rubber_log"));

        var pressure = fixture.emissions.stream().filter(emission -> emission.sourceLine() == 199
            || emission.sourceLine() == 201).toList();
        assertEquals(4, pressure.size());
        assertEquals(List.of("3", "3", "2", "2"), pressure.stream().map(emission ->
            emission.recipe().itemOutputs().getFirst().components()
                .get(NamespacedId.parse("gt6modern:block_state"))).toList());
        var lathe = fixture.emissions.stream().filter(emission -> emission.sourceLine() == 204).toList();
        assertEquals(2, lathe.size());
        assertEquals(List.of("\"gt6modern:wood\"", "\"gt6modern:wood_rubber\""), lathe.stream()
            .map(emission -> emission.recipe().itemOutputs().getFirst().components()
                .get(NamespacedId.parse("gt6modern:material_id"))).toList());
        assertTrue(fixture.emissions.stream().filter(emission -> emission.sourceLine() == 205)
            .allMatch(emission -> emission.recipe().durationTicks() == 3600
                && emission.recipe().energy().unitsPerTick() == 0
                && emission.recipe().fluidOutputs().getFirst().amountMb() == 200));
    }

    private static Fixture fixture(boolean rubberFluid, boolean gtLog, boolean ignored) {
        var registry = new OreDictionaryRuleRegistry();
        var emissions = new ArrayList<OreDictionaryEarlyWoodRules.Emission>();
        var sawing = new ArrayList<OreDictionaryEarlyWoodRules.Sawing>();
        var extractor = new ArrayList<OreDictionaryEarlyWoodRules.Extractor>();
        var pulverizing = new ArrayList<OreDictionaryEarlyWoodRules.Pulverizing>();
        var removeSmelting = new ArrayList<OreDictionaryEarlyWoodRules.RemoveSmelting>();
        var items = items();
        OreDictionaryEarlyWoodRules.install(registry,
            stack -> gtLog && stack.itemId().toString().equals("gt6modern:log1"),
            stack -> ignored && stack.itemId().toString().equals("example:ignored_log"), true,
            (material, form, count) -> Optional.of(form(material, form, count)),
            key -> Optional.ofNullable(items.get(key)),
            amount -> List.of(fluid("water", amount), fluid("distilled_water", amount)),
            (name, amount) -> name.equals("resin_rubber") && !rubberFluid
                ? Optional.empty() : Optional.of(fluid(name, amount)),
            map -> map.equals(RecipeMapId.gt6Modern("coke_oven"))
                ? StarterEnergyTypes.HEAT : StarterEnergyTypes.ELECTRICITY,
            emissions::add, sawing::add, extractor::add, pulverizing::add, removeSmelting::add);
        return new Fixture(registry, emissions, sawing, extractor, pulverizing, removeSmelting);
    }

    private static Map<String, RecipeItemStack> items() {
        var items = new HashMap<String, RecipeItemStack>();
        for (String key : List.of("IL.IC2_Resin", "IL.Resin", "IL.MaCu_Polished_Logs",
            "BlocksGT.Log1.wet", "BlocksGT.Log1.dry", "BlocksGT.Log1.fermented")) {
            items.put(key, stack("gt6modern:" + key.toLowerCase().replace('.', '_')));
        }
        items.put("minecraft:charcoal", stack("minecraft:charcoal"));
        items.put("BlocksGT.Beam2.normal", state("gt6modern:beam2", "3"));
        items.put("BlocksGT.Beam2.rubber", state("gt6modern:beam2", "2"));
        return items;
    }

    private static RecipeItemStack form(MaterialId material, String form, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack state(String id, String state) {
        var components = Map.of(NamespacedId.parse("gt6modern:block_state"), state);
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static FluidVolume fluid(String path, long amount) {
        return new FluidVolume(FluidId.gt6Modern(path), amount);
    }

    private record Fixture(OreDictionaryRuleRegistry registry,
        List<OreDictionaryEarlyWoodRules.Emission> emissions,
        List<OreDictionaryEarlyWoodRules.Sawing> sawing,
        List<OreDictionaryEarlyWoodRules.Extractor> extractor,
        List<OreDictionaryEarlyWoodRules.Pulverizing> pulverizing,
        List<OreDictionaryEarlyWoodRules.RemoveSmelting> removeSmelting) {}
}
