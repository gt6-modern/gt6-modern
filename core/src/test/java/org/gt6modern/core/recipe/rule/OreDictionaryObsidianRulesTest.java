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
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryObsidianRulesTest {
    @Test
    void lines80To83RetainHammerCrusherAndPulverizingSemantics() {
        var registry = new OreDictionaryRuleRegistry();
        var machines = new ArrayList<OreDictionaryObsidianRules.Emission>();
        var pulverizing = new ArrayList<OreDictionaryObsidianRules.Pulverizing>();
        OreDictionaryObsidianRules.install(registry, CatalogRecipeFormResolver::resolve,
            key -> Optional.empty(), ignored -> StarterEnergyTypes.KINETIC_PUSH,
            machines::add, pulverizing::add);
        var source = stack("minecraft:obsidian", 1);
        registry.register("obsidian/source", "blockSolidObsidian", source);

        assertEquals(List.of(81, 82), machines.stream()
            .map(OreDictionaryObsidianRules.Emission::sourceLine).toList());
        assertEquals(List.of("gt6modern:hammer", "gt6modern:crusher"), machines.stream()
            .map(emission -> emission.recipe().recipeMapId().toString()).toList());
        assertEquals(List.of(64L, 600L), machines.stream()
            .map(emission -> emission.recipe().durationTicks()).toList());
        assertEquals(List.of(10000), machines.getFirst().recipe().outputChances());
        assertEquals(List.of(10000, 2500), machines.get(1).recipe().outputChances());
        assertEquals(List.of(8L, 8L), machines.stream()
            .map(emission -> emission.recipe().itemOutputs().getFirst().itemCount()).toList());
        assertEquals(1, machines.get(1).recipe().itemOutputs().get(1).itemCount());

        assertEquals(1, pulverizing.size());
        var nativeRule = pulverizing.getFirst();
        assertEquals(83, nativeRule.sourceLine());
        assertEquals(source, nativeRule.input());
        assertEquals(8, nativeRule.primaryOutput().itemCount());
        assertEquals(1, nativeRule.secondaryOutput().itemCount());
        assertEquals(25, nativeRule.secondaryChance());
        assertTrue(nativeRule.overwrite());
    }

    @Test
    void crushedObsidianOutputKeepsRcThenHbmThenEightDustFallbackOrder() {
        var cases = List.of(
            new Case(Map.of("IL.RC_Crushed_Obsidian", stack("example:rc_crushed", 1)),
                "example:rc_crushed", 1),
            new Case(Map.of("IL.HBM_Crushed_Obsidian", stack("example:hbm_crushed", 1)),
                "example:hbm_crushed", 1),
            new Case(Map.of(), "gt6modern:form_dust", 8));
        for (var value : cases) {
            var registry = new OreDictionaryRuleRegistry();
            var machines = new ArrayList<OreDictionaryObsidianRules.Emission>();
            var pulverizing = new ArrayList<OreDictionaryObsidianRules.Pulverizing>();
            OreDictionaryObsidianRules.install(registry, CatalogRecipeFormResolver::resolve,
                key -> Optional.ofNullable(value.items().get(key)),
                ignored -> StarterEnergyTypes.KINETIC_PUSH, machines::add, pulverizing::add);
            registry.register("obsidian/fallback", "blockSolidObsidian",
                stack("minecraft:obsidian", 1));
            var output = machines.getFirst().recipe().itemOutputs().getFirst();
            assertEquals(value.outputId(), output.itemId().toString());
            assertEquals(value.count(), output.itemCount());
            assertEquals(output, pulverizing.getFirst().primaryOutput());
        }

        var both = new HashMap<String, RecipeItemStack>();
        both.put("IL.RC_Crushed_Obsidian", stack("example:rc_crushed", 1));
        both.put("IL.HBM_Crushed_Obsidian", stack("example:hbm_crushed", 1));
        var registry = new OreDictionaryRuleRegistry();
        var machines = new ArrayList<OreDictionaryObsidianRules.Emission>();
        OreDictionaryObsidianRules.install(registry, CatalogRecipeFormResolver::resolve,
            key -> Optional.ofNullable(both.get(key)), ignored -> StarterEnergyTypes.KINETIC_PUSH,
            machines::add, ignored -> {});
        registry.register("obsidian/priority", "blockSolidObsidian", stack("minecraft:obsidian", 1));
        assertEquals("example:rc_crushed",
            machines.getFirst().recipe().itemOutputs().getFirst().itemId().toString());
    }

    @Test
    void absentObsidianDustFailsClosedInsteadOfPublishingPartialCallbacks() {
        var registry = new OreDictionaryRuleRegistry();
        var machines = new ArrayList<OreDictionaryObsidianRules.Emission>();
        OreDictionaryObsidianRules.install(registry,
            (material, form, count) -> Optional.empty(), key -> Optional.empty(),
            ignored -> StarterEnergyTypes.KINETIC_PUSH, machines::add, ignored -> {});
        boolean failed = false;
        try {
            registry.register("obsidian/missing", "blockSolidObsidian",
                stack("minecraft:obsidian", 1));
        } catch (IllegalStateException expected) {
            failed = true;
        }
        assertTrue(failed);
        assertTrue(machines.isEmpty());
    }

    @Test
    void unrelatedOreNamesDoNotTriggerTheFamily() {
        var registry = new OreDictionaryRuleRegistry();
        var machines = new ArrayList<OreDictionaryObsidianRules.Emission>();
        var pulverizing = new ArrayList<OreDictionaryObsidianRules.Pulverizing>();
        OreDictionaryObsidianRules.install(registry, CatalogRecipeFormResolver::resolve,
            key -> Optional.empty(), ignored -> StarterEnergyTypes.KINETIC_PUSH,
            machines::add, pulverizing::add);
        registry.register("obsidian/foreign", "stoneObsidian", stack("minecraft:obsidian", 1));
        assertTrue(machines.isEmpty());
        assertTrue(pulverizing.isEmpty());
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Case(Map<String, RecipeItemStack> items, String outputId, long count) {}
}
