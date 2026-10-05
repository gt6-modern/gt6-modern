// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

final class AnvilStarterIronInputSelectorTest {
    private static final RecipeId IRON_ANVIL_ID =
        RecipeId.gt6Modern("forming/handlers_175/iron");
    private static final MaterialFormVariant IRON_INGOT =
        new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.INGOT);

    @Test
    void nativeProviderOutputKeepsCatalogBoundaryAndAnvilUsesStarterMaterialSelector() {
        var catalog = CompleteContentCatalog.loadDefault();
        assertFalse(catalog.supports(StarterMaterials.IRON_ID, "ingot"));
        var nativeIron = CatalogRecipeFormResolver.resolve(
            StarterMaterials.IRON_ID, "ingot", 1
        ).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:iron_ingot"), nativeIron.itemId());
        assertEquals(1, nativeIron.itemCount());
        assertTrue(nativeIron.components().isEmpty());
        assertTrue(nativeIron.materialForm().isEmpty());
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeItemSelector.CatalogMaterial(StarterMaterials.IRON_ID, "ingot"));

        UniversalProcessingRecipe recipe = ironAnvilRecipe();
        assertEquals(RecipeMapId.gt6Modern("anvil"), recipe.recipeMapId());
        assertEquals(2, recipe.itemInputs().size());
        assertEquals(List.of(1L, 1L), recipe.itemInputs().stream()
            .map(input -> input.itemCount()).toList());
        assertEquals(List.of(IRON_INGOT, IRON_INGOT), recipe.itemInputs().stream()
            .map(input -> assertInstanceOf(
                RecipeItemSelector.Material.class, input.selector()
            ).variant())
            .toList());

        assertEquals(1, recipe.itemOutputs().size());
        RecipeItemStack output = recipe.itemOutputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_ingot_double"), output.itemId());
        assertEquals(1, output.itemCount());
        assertEquals(Map.of(
            NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:iron\""
        ), output.components());
        assertTrue(output.materialForm().isEmpty());
    }

    @Test
    void starterMaterialSelectorAcceptsBothPhysicalIronIngotsAndRejectsWrongSemanticIdentity() {
        RecipeItemSelector.Material selector = assertInstanceOf(
            RecipeItemSelector.Material.class,
            ironAnvilRecipe().itemInputs().getFirst().selector()
        );

        assertTrue(selector.matches(stack("gt6modern:iron_ingot", IRON_INGOT)));
        assertTrue(selector.matches(stack("minecraft:iron_ingot", IRON_INGOT)));
        assertFalse(selector.matches(stack(
            "minecraft:iron_ingot",
            new MaterialFormVariant(StarterMaterials.COPPER, StarterMaterialForms.INGOT)
        )));
        assertFalse(selector.matches(stack(
            "minecraft:iron_ingot",
            new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.NUGGET)
        )));
    }

    private static UniversalProcessingRecipe ironAnvilRecipe() {
        return FormingRuleCatalog.all().stream()
            .filter(recipe -> recipe.id().equals(IRON_ANVIL_ID))
            .findFirst()
            .orElseThrow();
    }

    private static RecipeItemStack stack(String itemId, MaterialFormVariant materialForm) {
        return new RecipeItemStack(
            NamespacedId.parse(itemId), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.of(materialForm)
        );
    }
}
