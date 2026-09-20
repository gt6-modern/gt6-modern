// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionarySlimeballRulesTest {
    @Test
    void ordinarySlimeballEmitsAllSourceLines110To128WithExactQuantities() {
        var emitted = emit(stack("example:green_slime", 1), false, false, true);
        assertEquals(List.of(113, 114, 116, 117, 119, 124, 124, 125, 126, 127, 128),
            emitted.stream().map(OreDictionarySlimeballRules.Emission::sourceLine).toList());
        assertEquals(List.of(16L, 16L, 16L, 16L, 16L, 16L, 16L, 64L, 64L, 64L, 128L),
            emitted.stream().map(e -> e.recipe().durationTicks()).toList());
        assertEquals(3, emitted.get(2).recipe().selector());
        assertEquals(3, emitted.get(3).recipe().selector());
        assertEquals(1, emitted.get(0).recipe().itemOutputs().getFirst().itemCount());
        assertEquals(9, emitted.get(1).recipe().itemOutputs().getFirst().itemCount());
        assertEquals("gt6modern:form_dust_tiny", ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
            emitted.getFirst().recipe().itemInputs().get(1).selector()).itemId().toString());
        assertEquals(List.of(250L, 125L), List.of(
            emitted.get(7).recipe().fluidOutputs().getFirst().amountMb(),
            emitted.get(8).recipe().fluidOutputs().getFirst().amountMb()));
        assertEquals(List.of(72L, 250L), emitted.get(9).recipe().fluidOutputs().stream()
            .map(FluidVolume::amountMb).toList());
        assertEquals(50, emitted.get(10).recipe().fluidOutputs().getFirst().amountMb());
        assertEquals("example:slime_rubber",
            emitted.get(10).recipe().itemOutputs().getFirst().itemId().toString());
    }

    @Test
    void laterExcludedSlimesKeepBasicRecipesButSkipFluidExtractionBranch() {
        var emitted = emit(stack("example:animal_slime", 1), false, true, true);
        assertEquals(List.of(113, 114, 116, 117, 119),
            emitted.stream().map(OreDictionarySlimeballRules.Emission::sourceLine).toList());
    }

    @Test
    void tarOrNonIngredableSlimeFailsBeforeAnyEmission() {
        assertTrue(emit(stack("example:tar", 1), true, false, true).isEmpty());
        assertTrue(emit(stack("example:invalid", 1), false, false, false).isEmpty());
    }

    @Test
    void bluePinkAndSwetFamiliesRetainFluidFallbacksAndGenerifySourceLines() {
        var cases = List.of(
            new Colored("slimeballBlue", "slime_blue", 132, 133, 134, 135, 136, 137),
            new Colored("slimeballPink", "slime_pink", 141, 142, 143, 144, 145, 146),
            new Colored("slimeballSwet", "slime_green", 150, 151, 152, 153, 154, 155));
        for (var value : cases) {
            var registry = new OreDictionaryRuleRegistry();
            var emitted = new ArrayList<OreDictionarySlimeballRules.Emission>();
            var generified = new ArrayList<OreDictionarySlimeballRules.Generify>();
            install(registry, emitted, generified);
            registry.register("colored/" + value.name(), value.name(),
                stack("example:" + value.name().toLowerCase(java.util.Locale.ROOT), 1));
            assertEquals(List.of(value.mix(), value.mix(), value.squeeze(), value.juice(),
                value.centrifuge(), value.dry()),
                emitted.stream().map(OreDictionarySlimeballRules.Emission::sourceLine).toList());
            assertEquals(value.fluid(), emitted.get(2).recipe().fluidOutputs().getFirst()
                .fluidId().value().path());
            assertEquals(List.of(value.generify()),
                generified.stream().map(OreDictionarySlimeballRules.Generify::sourceLine).toList());
            assertEquals("minecraft:slime_ball", generified.getFirst().target().itemId().toString());
        }
    }

    @Test
    void animalSlimeAndJellyfishRetainTheirShortFamiliesAndChances() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = new ArrayList<OreDictionarySlimeballRules.Emission>();
        var generified = new ArrayList<OreDictionarySlimeballRules.Generify>();
        install(registry, emitted, generified);
        registry.register("animal", "slimeballAnimal", stack("example:animal_slime", 1));
        registry.register("jelly", "foodJellyfishraw", stack("example:jellyfish", 1));
        assertEquals(List.of(159, 159, 160, 163, 164, 165),
            emitted.stream().map(OreDictionarySlimeballRules.Emission::sourceLine).toList());
        assertEquals(List.of(9000, 7000), List.of(
            emitted.get(3).recipe().outputChances().getFirst(),
            emitted.get(4).recipe().outputChances().getFirst()));
        assertEquals(500, emitted.get(5).recipe().fluidOutputs().getFirst().amountMb());
        assertTrue(generified.isEmpty());
    }

    @Test
    void absentOptionalSc2RubberKeepsDryingFluidAndEveryOtherFamilyCallback() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = new ArrayList<OreDictionarySlimeballRules.Emission>();
        var generified = new ArrayList<OreDictionarySlimeballRules.Generify>();
        var items = items();
        items.remove("MD.SC2.ItemSlimeRubber");
        OreDictionarySlimeballRules.install(registry, ignored -> true, ignored -> false,
            ignored -> false, key -> Optional.ofNullable(items.get(key)),
            (large, small) -> List.of(fluid("minecraft:water", large),
                fluid("gt6modern:distilled_water", small)),
            (key, amount) -> fluid("gt6modern:" + key, amount),
            ignored -> StarterEnergyTypes.ELECTRICITY, generified::add, emitted::add);
        registry.register("ordinary/no_sc2", "slimeball", stack("example:ordinary_slime", 1));
        registry.register("blue/no_sc2", "slimeballBlue", stack("example:blue_slime", 1));

        assertEquals(List.of(113, 114, 116, 117, 119, 124, 124, 125, 126, 127, 128,
            132, 132, 133, 134, 135, 136), emitted.stream()
            .map(OreDictionarySlimeballRules.Emission::sourceLine).toList());
        for (var line : List.of(128, 136)) {
            var drying = emitted.stream().filter(value -> value.sourceLine() == line)
                .findFirst().orElseThrow().recipe();
            assertTrue(drying.itemOutputs().isEmpty());
            assertEquals(50, drying.fluidOutputs().getFirst().amountMb());
        }
        assertEquals(List.of(137), generified.stream()
            .map(OreDictionarySlimeballRules.Generify::sourceLine).toList());
    }

    private static List<OreDictionarySlimeballRules.Emission> emit(
            RecipeItemStack stack, boolean tar, boolean excluded, boolean ingredable) {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = new ArrayList<OreDictionarySlimeballRules.Emission>();
        var items = items();
        OreDictionarySlimeballRules.install(registry, ignored -> ingredable, ignored -> tar,
            ignored -> excluded, key -> Optional.ofNullable(items.get(key)),
            (large, small) -> List.of(fluid("minecraft:water", large),
                fluid("gt6modern:distilled_water", small)),
            (key, amount) -> fluid("gt6modern:" + key, amount),
            ignored -> StarterEnergyTypes.ELECTRICITY, ignored -> {}, emitted::add);
        registry.register("slime/event", "slimeball", stack);
        return emitted;
    }

    private static void install(OreDictionaryRuleRegistry registry,
            List<OreDictionarySlimeballRules.Emission> emitted,
            List<OreDictionarySlimeballRules.Generify> generified) {
        var items = items();
        OreDictionarySlimeballRules.install(registry, ignored -> true, ignored -> false,
            ignored -> false, key -> Optional.ofNullable(items.get(key)),
            (large, small) -> List.of(fluid("minecraft:water", large),
                fluid("gt6modern:distilled_water", small)),
            (key, amount) -> fluid("gt6modern:" + key, amount),
            ignored -> StarterEnergyTypes.ELECTRICITY, generified::add, emitted::add);
    }

    private static Map<String, RecipeItemStack> items() {
        var items = new HashMap<String, RecipeItemStack>();
        items.put("dust.blaze.u9", stack("gt6modern:form_dust_tiny", 1));
        items.put("dust.blaze", stack("gt6modern:form_dust", 1));
        items.put("minecraft:magma_cream", stack("minecraft:magma_cream", 1));
        items.put("OP.plantGtFiber.first", stack("gt6modern:form_plant_gt_fiber", 1));
        items.put("minecraft:string", stack("minecraft:string", 1));
        items.put("minecraft:lead", stack("minecraft:lead", 1));
        items.put("minecraft:piston", stack("minecraft:piston", 1));
        items.put("minecraft:sticky_piston", stack("minecraft:sticky_piston", 1));
        items.put("MD.SC2.ItemSlimeRubber", stack("example:slime_rubber", 1));
        items.put("minecraft:slime_ball", stack("minecraft:slime_ball", 1));
        return items;
    }

    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id), amount);
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Colored(String name, String fluid, int mix, int squeeze, int juice,
        int centrifuge, int dry, int generify) {}
}
