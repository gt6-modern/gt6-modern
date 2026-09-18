// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryLensAndFurRulesTest {
    @Test void allFiveSourceCallsMatchAndRetainTheirExactWorkAndTemplateConsumption() {
        var items = items();
        var registry = new OreDictionaryRuleRegistry();
        var emitted = install(registry, items);
        var lens = stack("example:white_lens", 7);
        var fur = stack("example:fur", 3);
        registry.register("lens/event", "craftingLensWhite", lens);
        registry.register("fur/event", "craftingFur", fur);
        assertEquals(List.of(75, 76, 77, 78, 99), emitted.stream().map(OreDictionaryLensAndFurRules.Emission::sourceLine).toList());
        assertEquals(List.of(64L, 128L, 128L, 128L, 16L), emitted.stream().map(e -> e.recipe().durationTicks()).toList());
        assertEquals(List.of("gt6modern:laser_engraver", "gt6modern:laser_engraver", "gt6modern:laser_engraver", "gt6modern:laser_engraver", "gt6modern:slicer"),
            emitted.stream().map(e -> e.recipe().recipeMapId().toString()).toList());
        assertEquals(List.of("minecraft:chiseled_stone_bricks", "minecraft:chiseled_stone_bricks", "gt6modern:basalt_bricks", "gt6modern:basalt_bricks", "minecraft:leather"),
            emitted.stream().map(e -> e.recipe().itemOutputs().getFirst().itemId().toString()).toList());
        var sources = List.of(items.get("minecraft:stone"), items.get("IL.Module_Stone_Generator"),
            items.get("IL.Module_Basalt_Generator"), items.get("IL.Module_Blackstone_Generator"));
        for (int i = 0; i < 4; i++) {
            var recipe = emitted.get(i).recipe();
            assertEquals(16, recipe.energy().unitsPerTick());
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(i == 0 ? 1 : 0, recipe.itemInputs().getFirst().itemCount());
            assertEquals(0, recipe.itemInputs().get(1).itemCount());
            var match = UniversalRecipeMatcher.match(recipe, List.of(sources.get(i), lens), List.of()).orElseThrow();
            assertEquals(i == 0 ? 1 : 0, match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(sources.get(i)), List.of()).isEmpty());
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(lens), List.of()).isEmpty());
        }
        var sliced = emitted.get(4).recipe();
        assertEquals(16, sliced.energy().unitsPerTick());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, sliced.energy().energyType());
        assertEquals(3, sliced.itemInputs().getFirst().itemCount());
        assertEquals(0, sliced.itemInputs().get(1).itemCount());
        assertEquals(3, UniversalRecipeMatcher.match(sliced, List.of(fur, items.get("IL.Shape_Slicer_Flat")), List.of())
            .orElseThrow().itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertTrue(UniversalRecipeMatcher.match(sliced, List.of(stack("example:fur", 2), items.get("IL.Shape_Slicer_Flat")), List.of()).isEmpty());
    }

    @Test void optionalOutputsHonorBothNestedFallbacksAndPreserveActualOutputComponents() {
        for (int availability = 0; availability < 3; availability++) {
            var items = items();
            if (availability >= 1) {
                items.put("IL.NePl_Basalt_Polished", state("example:nepl_basalt", Map.of("example:finish", "\"polished\"")));
                items.put("IL.NePl_Blackstone_Bricks", stack("example:nepl_blackstone", 1));
            }
            if (availability == 2) {
                items.put("IL.NeLi_Basalt_Polished", state("example:neli_basalt", Map.of("example:finish", "\"polished\"")));
                items.put("IL.NeLi_Blackstone_Bricks", stack("example:neli_blackstone", 1));
            }
            var registry = new OreDictionaryRuleRegistry();
            var emitted = install(registry, items);
            registry.register("lens", "craftingLensWhite", stack("example:lens", 1));
            assertEquals(4, emitted.size());
            var expectedBasalt = availability == 2 ? items.get("IL.NeLi_Basalt_Polished")
                : availability == 1 ? items.get("IL.NePl_Basalt_Polished") : items.get("gt6modern:basalt_bricks");
            var expectedBlackstone = availability == 2 ? items.get("IL.NeLi_Blackstone_Bricks")
                : availability == 1 ? items.get("IL.NePl_Blackstone_Bricks") : items.get("gt6modern:basalt_bricks");
            assertEquals(List.of(expectedBasalt), emitted.get(2).recipe().itemOutputs());
            assertEquals(List.of(expectedBlackstone), emitted.get(3).recipe().itemOutputs());
        }
    }

    @Test void replayAndLateEventsPreserveOriginalIdsWithoutSlugCollisionsOrForeignCallbacks() {
        var registry = new OreDictionaryRuleRegistry();
        var lens = stack("example:lens", 1);
        registry.register("mod:白/Lens", "craftingLensWhite", lens);
        var emitted = install(registry, items());
        registry.register("mod_白_Lens", "craftingLensWhite", lens);
        registry.register("mod:白/Lens", "craftingLensWhite", lens);
        registry.register("stone", "stoneNetherBrick", stack("minecraft:nether_bricks", 1));
        registry.register("obsidian", "blockSolidObsidian", stack("minecraft:obsidian", 1));
        assertEquals(8, emitted.size());
        assertEquals(8, emitted.stream().map(e -> e.recipe().id()).distinct().count());
        assertEquals(Collections.nCopies(4, "mod:白/Lens"), emitted.subList(0, 4).stream().map(OreDictionaryLensAndFurRules.Emission::eventId).toList());
        for (var emission : emitted) {
            var path = emission.recipe().id().toString();
            String encoded = path.substring(path.lastIndexOf('/') + 1);
            assertEquals(emission.eventId(), new String(HexFormat.of().parseHex(encoded), java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    @Test void sourceNbtProjectionNeverWeakensModernLensIdentity() {
        for (boolean legacy : List.of(false, true)) {
            var state = new HashMap<String, String>();
            state.put("example:color", "\"white\"");
            if (legacy) state.put("minecraft:custom_data", "{\"cut\":1}");
            var lens = state("example:lens", state);
            var registry = new OreDictionaryRuleRegistry();
            var emitted = install(registry, items());
            registry.register("lens", "craftingLensWhite", lens);
            assertEquals(4, emitted.size());
            var recipe = emitted.getFirst().recipe();
            assertEquals(!legacy, recipe.flags().noNBTChecks());
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(stack("minecraft:stone", 1), lens), List.of()).isPresent());
            state.put("example:color", "\"red\"");
            assertFalse(recipe.itemInputs().get(1).selector().matches(state("example:lens", state), true));
            if (legacy) {
                state.put("example:color", "\"white\"");
                state.put("minecraft:custom_data", "{\"cut\":2}");
                assertFalse(recipe.itemInputs().get(1).selector().matches(state("example:lens", state), false));
                assertTrue(recipe.itemInputs().get(1).selector().matches(state("example:lens", state), true));
            }
        }
    }

    @Test void missingRequiredIdentityFailsPublicationInsteadOfDroppingSourceCalls() {
        var items = items();
        items.remove("IL.Module_Basalt_Generator");
        var registry = new OreDictionaryRuleRegistry();
        assertThrows(IllegalStateException.class, () -> {
            install(registry, items);
            registry.register("lens", "craftingLensWhite", stack("example:lens", 1));
        });
    }

    private static List<OreDictionaryLensAndFurRules.Emission> install(OreDictionaryRuleRegistry registry, Map<String, RecipeItemStack> items) {
        var emitted = new ArrayList<OreDictionaryLensAndFurRules.Emission>();
        OreDictionaryLensAndFurRules.install(registry, key -> Optional.ofNullable(items.get(key)),
            map -> map.equals(RecipeMapId.gt6Modern("slicer")) ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.ELECTRICITY, emitted::add);
        return emitted;
    }

    private static Map<String, RecipeItemStack> items() {
        var items = new HashMap<String, RecipeItemStack>();
        for (String id : List.of("minecraft:stone", "minecraft:chiseled_stone_bricks", "minecraft:leather", "gt6modern:basalt_bricks")) items.put(id, stack(id, 1));
        items.put("IL.Module_Stone_Generator", stack("gt6modern:standalone_multi_item_random_tools_6000", 1));
        items.put("IL.Module_Basalt_Generator", stack("gt6modern:standalone_multi_item_random_tools_6001", 1));
        items.put("IL.Module_Blackstone_Generator", stack("gt6modern:standalone_multi_item_random_tools_6002", 1));
        items.put("IL.Shape_Slicer_Flat", stack("gt6modern:standalone_multi_item_technological_10901", 1));
        return items;
    }

    private static RecipeItemStack state(String id, Map<String, String> components) {
        var values = new TreeMap<NamespacedId, String>();
        components.forEach((key, value) -> values.put(NamespacedId.parse(key), value));
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), values, new RecipeComponentPatch(values, Set.of()), Optional.empty());
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
