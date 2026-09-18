// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodPotionRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodPotionGlowstoneRuleTest {
    @Test
    void sourceMemberExpansionIncludesVanillaOverrideAndNonStarterMaterialForms() {
        var index = new UniversalRecipeIndex(FoodPotionRuleCatalog.all());
        // Independent literal members from MT L1544-1545 and the three forms at Potions L182.
        for (String material : List.of("glowstone", "glowstone_ceres")) {
            for (String form : List.of("dust", "dust_small", "dust_tiny")) {
                long count = form.equals("dust") ? 1 : form.equals("dust_small") ? 4 : 9;
                boolean vanilla = material.equals("glowstone") && form.equals("dust");
                var components = vanilla ? Map.<NamespacedId, String>of() : Map.of(
                    NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\"");
                var item = new RecipeItemStack(NamespacedId.parse(vanilla
                    ? "minecraft:glowstone_dust" : "gt6modern:form_" + form), count,
                    Set.of(), components, RecipeComponentPatch.EMPTY, Optional.empty());
                var match = index.find(StarterRecipeMaps.DISTILLERY, List.of(item),
                    List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 750)),
                    StarterEnergyTypes.HEAT, 16);
                assertTrue(match.isPresent(), material + "/" + form + " has no ordered potion rule");
                assertEquals(48, match.orElseThrow().recipe().durationTicks());
                assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_thick"), 750)),
                    match.orElseThrow().recipe().fluidOutputs());
                assertEquals(count, match.orElseThrow().itemAllocations().getFirst().consumedCount());
            }
        }
    }
}
