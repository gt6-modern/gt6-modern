// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherExplosivePressRuleDefinitions;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OtherExplosivePressConsumptionTest {
    @Test
    void allSourcePressCallsRetainExpansionSelectorsAndZeroCountMoulds() {
        var silica = RuleMaterialProfiles.members("SiO2").stream().filter(profile ->
            CatalogRecipeFormResolver.resolve(profile.materialId(), "dust", 2).isPresent()
                && CatalogRecipeFormResolver.resolve(profile.materialId(), "block_dust", 2).isPresent()).toList();
        var recipes = OtherExplosivePressRuleDefinitions.all();
        assertEquals(20 + silica.size() * 4, recipes.size());
        assertTrue(recipes.stream().allMatch(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.PRESS)
            && recipe.energy().equals(new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16))
            && recipe.fluidInputs().isEmpty() && recipe.fluidOutputs().isEmpty()
            && recipe.flags().equals(new RecipeFlags(false, true, true))));
        for (int line : List.of(642, 643, 644, 645)) assertEquals(silica.size(), atLine(recipes, line).size());
        for (int line : List.of(647, 648, 649, 650, 652, 653, 654, 655,
                658, 659, 660, 661, 662, 663, 664, 665, 666, 667, 668, 669)) {
            assertEquals(1, atLine(recipes, line).size(), "fixed source line " + line);
        }

        var strong = atLine(recipes, 652).getFirst();
        assertEquals(2, strong.selector());
        assertEquals(64, strong.durationTicks());
        assertEquals(NamespacedId.parse("gt6modern:machine/placeable/32712"), strong.itemOutputs().getFirst().itemId());

        var small = atLine(recipes, 658).getFirst();
        assertEquals(0, small.selector());
        assertEquals(3, small.itemInputs().size());
        assertEquals(0, small.itemInputs().getFirst().itemCount(), "source IL mould count0 is a non-consumed catalyst");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_technological_10896"),
            ((RecipeItemSelector.Item) small.itemInputs().getFirst().selector()).itemId());
        assertEquals(NamespacedId.parse("gt6modern:form_bullet_gt_small"), small.itemOutputs().getFirst().itemId());
        assertEquals("\"gt6modern:technical/empty\"", small.itemOutputs().getFirst().components()
            .get(NamespacedId.parse("gt6modern:material_id")));

        assertEquals(NamespacedId.parse("minecraft:gunpowder"),
            ((RecipeItemSelector.Item) atLine(recipes, 642).getFirst().itemInputs().get(1).selector()).itemId());
        assertEquals(NamespacedId.parse("minecraft:gunpowder"),
            ((RecipeItemSelector.Item) atLine(recipes, 667).getFirst().itemInputs().get(1).selector()).itemId());
        assertEquals(NamespacedId.parse("gt6modern:form_dust_tiny"),
            ((RecipeItemSelector.Item) atLine(recipes, 661).getFirst().itemInputs().get(1).selector()).itemId());
        atLine(recipes, 642).stream().filter(recipe -> recipe.id().toString().endsWith("/glowstone"))
            .findFirst().ifPresent(recipe -> assertEquals(NamespacedId.parse("minecraft:glowstone_dust"),
                ((RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector()).itemId()));
    }

    private static List<UniversalProcessingRecipe> atLine(List<UniversalProcessingRecipe> recipes, int line) {
        String marker = "source_%04d".formatted(line);
        return recipes.stream().filter(recipe -> recipe.id().toString().contains(marker)).toList();
    }
}
