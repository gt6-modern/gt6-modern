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
import org.gt6modern.core.recipe.UniversalRecipeMatcher;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryTarRulesTest {
    @Test
    void sourceLines101To108EmitLaminatorTwoWatersAndSelectorThreeLoomRecipes() {
        var items = items();
        var registry = new OreDictionaryRuleRegistry();
        var emitted = new ArrayList<OreDictionaryTarRules.Emission>();
        OreDictionaryTarRules.install(registry, stack -> true,
            key -> Optional.ofNullable(items.get(key)),
            (large, small) -> List.of(fluid("minecraft:water", large),
                fluid("gt6modern:distilled_water", small)),
            amount -> fluid("gt6modern:glue", amount),
            ignored -> StarterEnergyTypes.ELECTRICITY, emitted::add);

        var tar = stack("example:tar", 1);
        registry.register("tar/event", "itemTar", tar);

        assertEquals(List.of(103, 105, 105, 107, 108),
            emitted.stream().map(OreDictionaryTarRules.Emission::sourceLine).toList());
        assertEquals(List.of("gt6modern:laminator", "gt6modern:mixer", "gt6modern:mixer",
            "gt6modern:loom", "gt6modern:loom"),
            emitted.stream().map(e -> e.recipe().recipeMapId().toString()).toList());
        assertTrue(emitted.stream().allMatch(e -> e.recipe().durationTicks() == 16
            && e.recipe().energy().unitsPerTick() == 16));

        var laminator = emitted.getFirst().recipe();
        assertEquals("minecraft:sticky_piston", laminator.itemOutputs().getFirst().itemId().toString());
        assertTrue(UniversalRecipeMatcher.match(laminator,
            List.of(tar, items.get("minecraft:piston")), List.of()).isPresent());

        for (int index = 1; index <= 2; index++) {
            var mixer = emitted.get(index).recipe();
            assertEquals(List.of(fluid("gt6modern:glue", 250)), mixer.fluidOutputs());
            assertEquals(index == 1 ? 250 : 200, mixer.fluidInputs().getFirst().amountMb());
            assertTrue(UniversalRecipeMatcher.match(mixer, List.of(tar), mixer.fluidInputs()).isPresent());
        }

        var fiberLoom = emitted.get(3).recipe();
        var stringLoom = emitted.get(4).recipe();
        assertEquals(3, fiberLoom.selector());
        assertEquals(3, stringLoom.selector());
        assertEquals(4, fiberLoom.itemInputs().get(1).itemCount());
        assertEquals(4, stringLoom.itemInputs().get(1).itemCount());
        assertEquals(2, fiberLoom.itemOutputs().getFirst().itemCount());
        assertEquals(2, stringLoom.itemOutputs().getFirst().itemCount());
        assertTrue(UniversalRecipeMatcher.match(fiberLoom,
            List.of(tar, withCount(items.get("OP.plantGtFiber.first"), 4)), List.of()).isPresent());
        assertTrue(UniversalRecipeMatcher.match(stringLoom,
            List.of(tar, withCount(items.get("minecraft:string"), 4)), List.of()).isPresent());
    }

    @Test
    void nonIngredableTarFailsClosedWithoutPartialEmission() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = new ArrayList<OreDictionaryTarRules.Emission>();
        OreDictionaryTarRules.install(registry, stack -> false,
            key -> Optional.ofNullable(items().get(key)),
            (large, small) -> List.of(fluid("minecraft:water", large)),
            amount -> fluid("gt6modern:glue", amount),
            ignored -> StarterEnergyTypes.ELECTRICITY, emitted::add);
        registry.register("tar/rejected", "itemTar", stack("example:tar", 1));
        assertTrue(emitted.isEmpty());
    }

    private static Map<String, RecipeItemStack> items() {
        var items = new HashMap<String, RecipeItemStack>();
        items.put("minecraft:piston", stack("minecraft:piston", 1));
        items.put("minecraft:sticky_piston", stack("minecraft:sticky_piston", 1));
        items.put("minecraft:lead", stack("minecraft:lead", 2));
        items.put("minecraft:string", stack("minecraft:string", 1));
        items.put("OP.plantGtFiber.first", stack("gt6modern:form_plant_gt_fiber", 1));
        return items;
    }

    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id), amount);
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }
}
