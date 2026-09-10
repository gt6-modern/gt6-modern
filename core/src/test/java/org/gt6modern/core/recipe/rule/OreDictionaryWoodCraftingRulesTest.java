// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryWoodCraftingRulesTest {
    @Test
    void wildcardLogsProbeConcreteMetadataAndPreserveTheSourceDoubleSawingScale() {
        var fixture = fixture(false, true);
        fixture.registry.register("wild/log", "logWood", state("example:log", "wildcard"));

        assertEquals(IntStream.rangeClosed(0, 17).boxed().toList(), fixture.probedMetadata);
        assertEquals(List.of(0, 2, 16), fixture.sawing.stream()
            .map(OreDictionaryWoodCraftingRules.Sawing::metadata).toList());
        assertTrue(fixture.sawing.stream().allMatch(call -> call.sourceLine() == 214
            && call.energyPerTick() == 16 && call.durationTicks() == 128
            && !call.foodItem() && call.lubricantAmount() == 5
            && call.outputs().getFirst().itemCount() == 9
            && call.outputs().get(1).itemId().toString().equals("gt6modern:form_dust")
            && call.outputs().get(1).itemCount() == 1
            && call.outputs().get(2).itemId().toString().equals("gt6modern:form_dust_small")
            && call.outputs().get(2).itemCount() == 2));
        assertEquals(List.of(215, 216, 217, 215, 216, 217, 215, 216, 217),
            fixture.crafting.stream().map(OreDictionaryWoodCraftingRules.Crafting::sourceLine).toList());
        assertEquals(List.of(5L, 4L), fixture.crafting.stream()
            .filter(call -> call.metadata() == 0 && call.output().isPresent())
            .map(call -> call.output().orElseThrow().itemCount()).toList());
        assertEquals(List.of(
                OreDictionaryWoodCraftingRules.CraftingKind.REMOVE,
                OreDictionaryWoodCraftingRules.CraftingKind.SHAPED,
                OreDictionaryWoodCraftingRules.CraftingKind.SHAPELESS),
            fixture.crafting.stream().filter(call -> call.metadata() == 0)
                .map(OreDictionaryWoodCraftingRules.Crafting::kind).toList());
        assertEquals(Optional.of("s"), fixture.crafting.stream()
            .filter(call -> call.metadata() == 0 && call.sourceLine() == 216)
            .findFirst().orElseThrow().toolSymbol());
        assertTrue(fixture.crafting.stream().filter(call -> call.output().isPresent())
            .map(call -> call.addFlags().orElseThrow())
            .allMatch(flags -> flags.buffered() && flags.protectedFromRemoval()
                && !flags.checkCollisions() && flags.onlyIfHasResult()));
        assertTrue(fixture.crafting.stream().filter(call -> call.kind()
            == OreDictionaryWoodCraftingRules.CraftingKind.REMOVE)
            .allMatch(call -> call.addFlags().isEmpty()));
    }

    @Test
    void concreteLogsUseOneSawingScaleAndNerfedCraftingCounts() {
        var fixture = fixture(true, false);
        fixture.registry.register("oak/log", "logWood", state("example:log", "3"));

        assertEquals(1, fixture.sawing.size());
        assertEquals(224, fixture.sawing.getFirst().sourceLine());
        assertEquals(6, fixture.sawing.getFirst().outputs().getFirst().itemCount());
        assertEquals(List.of(225, 226, 227), fixture.crafting.stream()
            .map(OreDictionaryWoodCraftingRules.Crafting::sourceLine).toList());
        assertEquals(List.of(4L, 2L), fixture.crafting.stream()
            .filter(call -> call.output().isPresent())
            .map(call -> call.output().orElseThrow().itemCount()).toList());
    }

    @Test
    void missingCraftingResultLeavesTheSourceRecipeUntouched() {
        var fixture = fixture(false, false);
        fixture.registry.register("missing/log", "logWood", state("example:missing_log", "4"));
        assertTrue(fixture.sawing.isEmpty());
        assertTrue(fixture.crafting.isEmpty());
    }

    @Test
    void rubberUsesRubberWoodDustAndSourceGuardsLeaveCraftingUntouched() {
        var fixture = fixture(false, false);
        fixture.registry.register("rubber/log", "logRubber", state("example:rubber_log", "3"));
        assertEquals("\"gt6modern:wood_rubber\"", fixture.sawing.getFirst().outputs().get(1)
            .components().get(NamespacedId.parse("gt6modern:material_id")));

        var guardedRegistry = new OreDictionaryRuleRegistry();
        var guardedSawing = new ArrayList<OreDictionaryWoodCraftingRules.Sawing>();
        var guardedCrafting = new ArrayList<OreDictionaryWoodCraftingRules.Crafting>();
        OreDictionaryWoodCraftingRules.install(guardedRegistry,
            stack -> stack.itemId().toString().equals("gt6modern:log1"),
            stack -> stack.itemId().toString().equals("example:ignored_log"),
            stack -> false, (stack, metadata) -> stack,
            stack -> Optional.of(withCount(stack("example:planks"), 4)), true,
            (material, form, count) -> Optional.of(form(material, form, count)),
            guardedSawing::add, guardedCrafting::add);
        guardedRegistry.register("gt/log", "logWood", state("gt6modern:log1", "0"));
        guardedRegistry.register("ignored/log", "logWood", state("example:ignored_log", "0"));
        assertTrue(guardedSawing.isEmpty());
        assertTrue(guardedCrafting.isEmpty());
    }

    private static Fixture fixture(boolean nerfed, boolean wildcard) {
        var registry = new OreDictionaryRuleRegistry();
        var probed = new ArrayList<Integer>();
        var sawing = new ArrayList<OreDictionaryWoodCraftingRules.Sawing>();
        var crafting = new ArrayList<OreDictionaryWoodCraftingRules.Crafting>();
        OreDictionaryWoodCraftingRules.install(registry,
            stack -> false, stack -> false,
            stack -> wildcard && component(stack, "gt6modern:block_state").equals("wildcard"),
            (stack, metadata) -> state(stack.itemId().toString(), Integer.toString(metadata)),
            stack -> {
                int metadata = Integer.parseInt(component(stack, "gt6modern:block_state"));
                probed.add(metadata);
                return metadata == 0 || metadata == 2 || metadata == 16
                    || !wildcard && metadata == 3
                    ? Optional.of(withCount(stack("example:planks"), 4)) : Optional.empty();
            },
            nerfed,
            (material, form, count) -> Optional.of(form(material, form, count)),
            sawing::add, crafting::add);
        return new Fixture(registry, probed, sawing, crafting);
    }

    private static String component(RecipeItemStack stack, String id) {
        return stack.components().get(NamespacedId.parse(id));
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

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }

    private record Fixture(OreDictionaryRuleRegistry registry, List<Integer> probedMetadata,
        List<OreDictionaryWoodCraftingRules.Sawing> sawing,
        List<OreDictionaryWoodCraftingRules.Crafting> crafting) {}
}
