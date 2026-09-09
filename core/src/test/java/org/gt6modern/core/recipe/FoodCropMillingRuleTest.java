// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropMillingRuleTest {
    @Test
    void riceMillingKeepsBothSourceProductsAndRejectsAlreadyMilledDust() {
        // Crops161 delegates to RM958-959: power4 means64 ticks in BOTH maps,
        // with grass as a real second output, not a chance-only or fluid byproduct.
        var tags = Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_rice"));
        var rice = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_12007"),
            1, tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var identity = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:rice\"");
        var dust = new RecipeItemStack(NamespacedId.parse("gt6modern:form_dust"), 1,
            tags, identity, new RecipeComponentPatch(identity, Set.of()), Optional.empty());
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(rice, dust)));
        for (boolean shredder : List.of(false, true)) {
            var map = shredder ? StarterRecipeMaps.SHREDDER : StarterRecipeMaps.MORTAR;
            var energy = shredder ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, List.of(rice), List.of(), energy, 16).orElseThrow().recipe();
            assertEquals(64, recipe.durationTicks());
            assertEquals(2, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:form_dust"), recipe.itemOutputs().getFirst().itemId());
            assertEquals("\"gt6modern:rice\"", recipe.itemOutputs().getFirst().components()
                .get(NamespacedId.parse("gt6modern:material_id")));
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12000"),
                recipe.itemOutputs().get(1).itemId());
            assertEquals(1, recipe.itemOutputs().get(1).itemCount());
            assertEquals(List.of(10000, 10000), recipe.outputChances());
            assertTrue(index.find(map, List.of(dust), List.of(), energy, 16).isEmpty());
        }
    }
}
