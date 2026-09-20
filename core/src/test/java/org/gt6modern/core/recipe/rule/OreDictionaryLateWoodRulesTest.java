// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryLateWoodRulesTest {
    @Test
    void slabAndEachPlankNameEmitExactGenerifyAndAssemblerSourceCalls() {
        var fixture = fixture(false, true, true);
        fixture.registry.register("slab/oak", "slabWood", stack("example:oak_slab"));
        for (String name : List.of("plankSkyroot", "plankWeedwood", "plankWood")) {
            fixture.registry.register(name, name, stack("example:" + name.toLowerCase(Locale.ROOT)));
        }

        assertEquals(4, fixture.generify.size());
        assertEquals(List.of(232, 235, 235, 235), fixture.generify.stream()
            .map(OreDictionaryLateWoodRules.Generify::sourceLine).toList());
        assertEquals("gt6modern:plank_slab", fixture.generify.getFirst().target().itemId().toString());
        assertEquals("gt6modern:plank", fixture.generify.get(1).target().itemId().toString());

        assertEquals(54, fixture.emissions.size());
        var first = fixture.emissions.subList(0, 9);
        assertEquals(List.of(237, 238, 242, 243, 244, 245, 246, 247, 248), first.stream()
            .map(OreDictionaryLateWoodRules.Emission::sourceLine).toList());
        assertEquals(List.of(32L, 64L, 16L, 32L, 48L, 64L, 96L, 128L, 64L), first.stream()
            .map(emission -> emission.recipe().durationTicks()).toList());
        assertEquals(List.of(0, 0, 1, 2, 3, 4, 6, 8, 0), first.stream()
            .map(emission -> emission.recipe().selector()).toList());
        assertEquals(List.of(8L, 8L, 1L, 2L, 3L, 4L, 2L, 8L, 6L), first.stream()
            .map(emission -> emission.recipe().itemInputs().getFirst().itemCount()).toList());
        assertEquals(2, first.get(1).recipe().itemInputs().size());
        var diamond = (RecipeItemSelector.Item) first.get(1).recipe().itemInputs().get(1).selector();
        assertEquals(NamespacedId.parse("gt6modern:form_gem"), diamond.itemId());
        assertEquals("\"gt6modern:diamond\"",
            diamond.components().get(NamespacedId.parse("gt6modern:material_id")));
        assertEquals(3, first.get(8).recipe().itemInputs().get(1).itemCount());
        assertEquals("minecraft:bookshelf", first.get(8).recipe().itemOutputs().getFirst().itemId().toString());
    }

    @Test
    void ignoredPlankStopsOnlyAfterGenerifyAndAssemblerCalls() {
        var fixture = fixture(true, true, true);
        fixture.registry.register("ignored", "plankWood", stack("example:ignored_plank"));
        assertEquals(1, fixture.generify.size());
        assertEquals(9, fixture.emissions.size());
        assertTrue(fixture.emissions.stream().allMatch(emission -> emission.sourceLine() <= 248));
    }

    @Test
    void availablePolishedAndTreatedOutputsProduceAllNineExactOilBaths() {
        var fixture = fixture(false, true, true);
        fixture.registry.register("oak", "plankWood", stack("example:oak_plank"));
        var baths = fixture.emissions.stream().filter(emission -> emission.sourceLine() >= 253).toList();
        assertEquals(List.of(253, 254, 257, 258, 259, 260, 261, 262, 263), baths.stream()
            .map(OreDictionaryLateWoodRules.Emission::sourceLine).toList());
        assertEquals(List.of(1000L, 500L, 100L, 100L, 100L, 100L, 100L, 100L, 100L), baths.stream()
            .map(emission -> emission.recipe().fluidInputs().getFirst().amountMb()).toList());
        assertEquals(List.of("gt6modern:polished_planks", "gt6modern:polished_planks",
            "gt6modern:ie_treated_planks", "gt6modern:ie_treated_planks",
            "gt6modern:ie_treated_planks", "gt6modern:ie_treated_planks",
            "gt6modern:ie_treated_planks", "gt6modern:ie_treated_planks",
            "gt6modern:ie_treated_planks"), baths.stream()
            .map(emission -> emission.recipe().itemOutputs().getFirst().itemId().toString()).toList());
        assertTrue(baths.stream().allMatch(emission -> emission.recipe().energy().unitsPerTick() == 0
            && emission.recipe().durationTicks() == 144));
    }

    @Test
    void absentForeignBathOutputsDropOnlyTheirOwnCallsAndUseTreatedFallback() {
        var fixture = fixture(false, false, false);
        fixture.registry.register("oak", "plankWood", stack("example:oak_plank"));
        assertEquals(9, fixture.emissions.size(), "assembler calls remain when every foreign bath output is absent");
        assertEquals(1, fixture.generify.size());

        var fallback = fixture(false, false, true);
        fallback.registry.register("oak", "plankWood", stack("example:oak_plank"));
        var baths = fallback.emissions.stream().filter(emission -> emission.sourceLine() >= 257).toList();
        assertEquals(7, baths.size());
        assertTrue(baths.stream().allMatch(emission -> emission.recipe().itemOutputs().getFirst()
            .itemId().toString().equals("gt6modern:treated_planks")));
    }

    private static Fixture fixture(boolean ignored, boolean polished, boolean treated) {
        var registry = new OreDictionaryRuleRegistry();
        var emissions = new ArrayList<OreDictionaryLateWoodRules.Emission>();
        var generify = new ArrayList<OreDictionaryLateWoodRules.Generify>();
        var items = items();
        if (!polished) items.remove("IL.MaCu_Polished_Planks");
        if (!treated) {
            items.remove("IL.IE_Treated_Planks");
            items.remove("IL.Treated_Planks");
        } else if (!polished) {
            items.remove("IL.IE_Treated_Planks");
        }
        OreDictionaryLateWoodRules.install(registry,
            stack -> ignored && stack.itemId().toString().equals("example:ignored_plank"),
            (material, form, count) -> Optional.of(form(material, form, count)),
            key -> Optional.ofNullable(items.get(key)),
            (name, amount) -> Optional.of(new FluidVolume(FluidId.gt6Modern(name), amount)),
            ignoredMap -> StarterEnergyTypes.ELECTRICITY,
            generify::add, emissions::add);
        return new Fixture(registry, emissions, generify);
    }

    private static Map<String, RecipeItemStack> items() {
        var items = new HashMap<String, RecipeItemStack>();
        for (String id : List.of("minecraft:note_block", "minecraft:jukebox", "minecraft:oak_button",
            "minecraft:oak_pressure_plate", "minecraft:oak_trapdoor", "minecraft:crafting_table",
            "minecraft:oak_door", "minecraft:chest", "minecraft:book", "minecraft:bookshelf")) {
            items.put(id, stack(id));
        }
        items.put("IL.Plank_Slab", stack("gt6modern:plank_slab"));
        items.put("IL.Plank", stack("gt6modern:plank"));
        items.put("IL.MaCu_Polished_Planks", stack("gt6modern:polished_planks"));
        items.put("IL.IE_Treated_Planks", stack("gt6modern:ie_treated_planks"));
        items.put("IL.Treated_Planks", stack("gt6modern:treated_planks"));
        return items;
    }

    private static RecipeItemStack form(MaterialId material, String form, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Fixture(OreDictionaryRuleRegistry registry,
        List<OreDictionaryLateWoodRules.Emission> emissions,
        List<OreDictionaryLateWoodRules.Generify> generify) {}
}
