// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FormingRuleCatalogTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");

    @Test
    void rollingAllocatesOneCopperIngotAndEmitsOneCopperPlate() {
        var index = index(profile(Set.of("SMITHABLE", "FURNACE", "SOFT"), 0));
        var match = index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "copper", 2)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
        assertEquals(1, match.itemAllocations().size());
        assertEquals(1, match.itemAllocations().getFirst().consumedCount());
        assertEquals(0, match.itemAllocations().getFirst().slotIndex());
        assertEquals(16, match.recipe().durationTicks());
        assertTrue(match.recipe().flags().noNBTChecks(),
            "Recipe942-945 marks plain legacy prefix inputs as no-NBT-checks; modern material components remain required");
        RecipeItemStack result = match.recipe().itemOutputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), result.itemId());
        assertEquals(1, result.itemCount());
        assertEquals("\"gt6modern:copper\"", result.componentPatch().added().get(MATERIAL));
    }

    @Test
    void sameItemWithTinComponentCannotSpendCopperRecipeInput() {
        var index = index(profile(Set.of("SMITHABLE", "FURNACE"), 0));
        assertTrue(index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "tin", 1)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "copper", 1)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 15).isEmpty());
    }

    @Test
    void hardRollingRoundsFractionalUnitCostsUpAndHonoursToolQuality() {
        // Handlers L262: nugget=U/9, multiplier256, quality2 => ceil(768/9)=86.
        var match = index(profile(Set.of("SMITHABLE"), 2)).find(
            StarterRecipeMaps.ROLLING_MILL, List.of(stack("nugget", "copper", 1)),
            List.of(), StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
        assertEquals(86, match.recipe().durationTicks());
        assertEquals(NamespacedId.parse("gt6modern:form_plate_tiny"),
            match.recipe().itemOutputs().getFirst().itemId());
    }

    @Test
    void coatedAndNonSmithableProfilesNeverObtainRollingRecipes() {
        for (Set<String> properties : List.of(Set.of("FURNACE"),
            Set.of("SMITHABLE", "FURNACE", "COATED"),
            Set.of("SMITHABLE", "FURNACE", "ANTIMATTER"))) {
            assertTrue(index(profile(properties, 0)).find(StarterRecipeMaps.ROLLING_MILL,
                List.of(stack("ingot", "copper", 1)), List.of(),
                StarterEnergyTypes.KINETIC_ROTATION, 16).isEmpty());
        }
    }

    private static UniversalRecipeIndex index(RuleMaterialProfile profile) {
        return new UniversalRecipeIndex(FormingRuleCatalog.rollingMill(
            CompleteContentCatalog.loadDefault(), List.of(profile)));
    }

    private static RuleMaterialProfile profile(Set<String> properties, int quality) {
        RuleMaterialTarget self = new RuleMaterialTarget(COPPER, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(COPPER, quality, 1357, 2835, 8.96,
            properties, self, self, self, self);
    }

    private static RecipeItemStack stack(String form, String material, long count) {
        Map<NamespacedId, String> components = Map.of(MATERIAL, "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
