// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryStoneRulesTest {
    @Test void lateNetherBrickRegistrationRetainsFourIndependentChanceOutputs() {
        var registry = new OreDictionaryRuleRegistry();
        var brick = stack("minecraft:nether_bricks", 1);
        registry.register("vanilla/nether_bricks", "stoneNetherBrick", brick);
        var emissions = new ArrayList<OreDictionaryStoneRules.Emission>();
        OreDictionaryStoneRules.install(registry, (material, form, count) -> Optional.empty(),
            map -> StarterEnergyTypes.KINETIC_PUSH, emissions::add);
        var index = new UniversalRecipeIndex(emissions.stream().map(OreDictionaryStoneRules.Emission::recipe).toList());
        var hammer = index.findManual(RecipeMapId.gt6Modern("hammer"), List.of(brick), List.of(), 16).orElseThrow().recipe();
        assertEquals(List.of(stack("minecraft:nether_brick", 3)), hammer.itemOutputs());
        var crusher = index.find(RecipeMapId.gt6Modern("crusher"), List.of(brick), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
        assertEquals(List.of(10000, 9000, 8000, 7000), crusher.outputChances());
        assertEquals(Collections.nCopies(4, stack("minecraft:nether_brick", 1)), crusher.itemOutputs());
        assertEquals(16, crusher.durationTicks());
        assertEquals(List.of(87, 88), emissions.stream().map(OreDictionaryStoneRules.Emission::sourceLine).toList());
        registry.register("vanilla/nether_bricks", "stoneNetherBrick", brick);
        assertEquals(2, emissions.size());
    }

    @Test void stoneCallbacksUseActualAvailableRockOutputsAndDoNotCrossNames() {
        var registry = new OreDictionaryRuleRegistry();
        var emissions = new ArrayList<OreDictionaryStoneRules.Emission>();
        OreDictionaryStoneRules.install(registry, (material, form, count) -> {
            assertEquals("rock_gt", form);
            assertEquals(4, count);
            return material.toString().equals("gt6modern:netherrack")
                ? Optional.of(stack("gt6modern:netherrack_rock", count)) : Optional.empty();
        }, map -> StarterEnergyTypes.KINETIC_PUSH, emissions::add);
        var netherrack = stack("minecraft:netherrack", 1);
        registry.register("netherrack", "stoneNetherrack", netherrack);
        registry.register("endstone", "stoneEndstone", stack("minecraft:end_stone", 1));
        registry.register("unrelated", "stoneOther", stack("minecraft:stone", 1));
        var index = new UniversalRecipeIndex(emissions.stream().map(OreDictionaryStoneRules.Emission::recipe).toList());
        var recipe = index.findManual(RecipeMapId.gt6Modern("hammer"), List.of(netherrack), List.of(), 16).orElseThrow().recipe();
        assertEquals(List.of(stack("gt6modern:netherrack_rock", 4)), recipe.itemOutputs());
        assertEquals(List.of(91, 92), emissions.stream().map(OreDictionaryStoneRules.Emission::sourceLine).toList());
        assertTrue(index.findManual(RecipeMapId.gt6Modern("hammer"), List.of(stack("minecraft:end_stone", 1)), List.of(), 16).isEmpty());
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
