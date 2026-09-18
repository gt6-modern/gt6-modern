// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodRawMeatPreparationRuleTest {
    @Test
    void unknownRawMeatKeepsSpoilageAndMortarFallbacks() {
        // Food354-355: absent item data gives rotten flesh and MeatRaw1U.
        var meat = item("example:raw_meat", "listAllmeatraw");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(meat)));
        var spoilage = index.find(StarterRecipeMaps.FERMENTER, List.of(meat), List.of(),
            StarterEnergyTypes.HEAT, 16).orElseThrow().recipe();
        assertEquals(288, spoilage.durationTicks());
        assertEquals(NamespacedId.parse("minecraft:rotten_flesh"), spoilage.itemOutputs().getFirst().itemId());
        var mortar = index.find(StarterRecipeMaps.MORTAR, List.of(meat), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
        assertEquals(16, mortar.durationTicks());
        assertMaterial(mortar.itemOutputs().getFirst(), "meat_raw");
    }

    @Test
    void rawFishUsesOnlyItsFishMortarFallbackAndAllSubstitutesAreRejected() {
        // Food354 guard prevents the overlapping meat name from creating a
        // rotten-flesh route; Food376 supplies FishRaw1U in the Mortar.
        var fish = item("example:raw_fish", "listAllmeatraw", "listAllfishraw");
        var substitute = item("example:soy_meat", "listAllmeatraw", "listAllmeatsubstitute");
        var fishIndex = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(fish)));
        assertTrue(fishIndex.find(StarterRecipeMaps.FERMENTER, List.of(fish), List.of(),
            StarterEnergyTypes.HEAT, 16).isEmpty());
        var mortar = fishIndex.find(StarterRecipeMaps.MORTAR, List.of(fish), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
        assertMaterial(mortar.itemOutputs().getFirst(), "fish_raw");
        var substituteIndex = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute)));
        assertTrue(substituteIndex.find(StarterRecipeMaps.FERMENTER, List.of(substitute), List.of(),
            StarterEnergyTypes.HEAT, 16).isEmpty());
        assertTrue(substituteIndex.find(StarterRecipeMaps.MORTAR, List.of(substitute), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
    }

    @Test
    void vanillaFishMortarUsesItsActualItemCompositionInsteadOfTheNullDataFallback() {
        // LoaderItemData L2597-2600 supplies an unprefixed composition. Food L384
        // therefore keeps FishRaw 2U for cod/salmon/tropical fish and FishRaw
        // 1U for pufferfish. The half-yield belongs only to Food L408-413 oil
        // extraction, not this Mortar listener. A missing material-form identity is
        // not equivalent to missing OreDictItemData.
        for (String fish : List.of("cod", "salmon", "tropical_fish", "pufferfish")) {
            var input = item("minecraft:" + fish, "listAllfishraw");
            var expansion = FoodItemRuleCatalog.expandWithSources(List.of(input));
            var recipe = new UniversalRecipeIndex(expansion.recipes()).find(
                StarterRecipeMaps.MORTAR, List.of(input), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            var output = recipe.itemOutputs().getFirst();
            assertEquals(NamespacedId.parse("gt6modern:form_dust"), output.itemId());
            assertEquals(fish.equals("pufferfish") ? 1 : 2, output.itemCount());
            assertEquals("\"gt6modern:fish_raw\"", output.componentPatch().added()
                .get(NamespacedId.parse("gt6modern:material_id")));
            assertEquals("384", expansion.sources().get(recipe.id()).legacyLines());
        }
    }

    @Test
    void vanillaMeatMortarUsesItsActualUnprefixedCompositionBranch() {
        // LoaderItemData registers these as MeatRaw 2U + Bone U/9. Food L364
        // sums only MEAT material and keeps the unprefixed-composition branch.
        for (String meat : List.of("beef", "porkchop", "chicken")) {
            var input = item("minecraft:" + meat, "listAllmeatraw");
            var expansion = FoodItemRuleCatalog.expandWithSources(List.of(input));
            var recipe = new UniversalRecipeIndex(expansion.recipes()).find(
                StarterRecipeMaps.MORTAR, List.of(input), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertMaterial(recipe.itemOutputs().getFirst(), "meat_raw", 2);
            assertEquals("364", expansion.sources().get(recipe.id()).legacyLines());
        }
    }

    private static void assertMaterial(RecipeItemStack output, String material) {
        assertMaterial(output, material, 1);
    }

    private static void assertMaterial(RecipeItemStack output, String material, long count) {
        assertEquals(NamespacedId.parse("gt6modern:form_dust"), output.itemId());
        assertEquals(count, output.itemCount());
        assertEquals("\"gt6modern:" + material + "\"", output.componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
    }

    private static RecipeItemStack item(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
