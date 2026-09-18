// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Other53-105: actual independent compound units, including source nested prefix choices. */
class CompoundMixingConsumptionTest {
    @Test void copperThreeAndTinOneProduceThirtySixIndependentBronzeCompounds() {
        match(List.of(material("dust", "copper", 3), material("dust", "tin", 1)), 0, 36, 64, 4);
    }
    @Test void thirtySixArsenicCopperCompoundsAndOneTinDustProduceFortyFiveCompounds() {
        match(List.of(compound(3, 36), material("dust", "tin", 1)), 4, 45, 80, 37);
    }
    @Test void tinyNuggetAndScrapCrossProductKeepsFourCompoundYield() {
        for (String first : List.of("dust_tiny", "nugget", "scrap_gt")) {
            for (String second : List.of("dust_tiny", "nugget", "scrap_gt")) {
                match(List.of(material(first, "copper", 3), material(second, "tin", 1)), 0, 4, 8, 4);
            }
        }
    }
    private static void match(List<RecipeItemStack> inputs, int meta, int output, int duration, int consumed) {
        var match = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.parse("gt6modern:mixer"),
            inputs, List.of(), StarterEnergyTypes.KINETIC_ROTATION, 16);
        assertTrue(match.isPresent(), "Pinned Other compound mixing must consume source item identities: " + inputs);
        var actual = match.orElseThrow();
        assertEquals(compound(meta, output), actual.recipe().itemOutputs().getFirst());
        assertEquals(duration, actual.recipe().durationTicks());
        assertEquals(consumed, actual.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertEquals(List.of(10000), actual.recipe().outputChances());
    }
    private static RecipeItemStack compound(int meta, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_random_tools_" + meta), count,
            Set.of(), Map.of(), new RecipeComponentPatch(Map.of(), Set.of()), Optional.empty());
    }
    private static RecipeItemStack material(String form, String material, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
