// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

final class CatalogFoundationContractsTest {

    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");

    @Test
    void catalogFormsAndVocabularyContracts() {
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        assertEquals(452, content.forms().size(), "catalog form count");
        assertTrue(content.form("dust_small").isPresent(), "dust_small present");
        assertTrue(content.supports(COPPER, "dust_small"), "copper supports dust_small");

        assertEquals("dust_small", CatalogFormVocabulary.catalogPath("small_dust"));
        assertEquals("dust_small", CatalogFormVocabulary.catalogPath("dust_small"));
        assertEquals("dust_tiny", CatalogFormVocabulary.catalogPath("tiny_dust"));
        assertEquals("dust_tiny", CatalogFormVocabulary.catalogPath("dust_tiny"));
        assertEquals("ingot", CatalogFormVocabulary.catalogPath("ingot"));

        assertEquals("small_dust", CatalogFormVocabulary.registryPath("dust_small"));
        assertEquals("tiny_dust", CatalogFormVocabulary.registryPath("dust_tiny"));
        assertEquals("ingot", CatalogFormVocabulary.registryPath("ingot"));

        CatalogFormVocabulary.requireCatalogCoversRegistryForms(
            StarterMaterialForms.createRegistry(), content);
    }

    @Test
    void shippedFormGuardRejectsMissingForm() {
        MaterialFormRegistry registry = StarterMaterialForms.createRegistry();
        registry.register(new MaterialForm(
            MaterialFormId.gt6Modern("missing_form"), Set.of(MaterialTags.DUST_FORMS)));
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
            () -> CatalogFormVocabulary.requireCatalogCoversRegistryForms(
                registry, CompleteContentCatalog.loadDefault()));
        assertTrue(thrown.getMessage().contains("missing_form"), thrown.getMessage());
    }

    @Test
    void exactMaterialAliasRoundTrip() {
        MaterialId calciumCarbonate = MaterialId.gt6Modern("calcium_carbonate");
        MaterialId calcite = MaterialId.gt6Modern("calcite");
        MaterialId manganeseDioxide = MaterialId.gt6Modern("manganese_dioxide");
        MaterialId pyrolusite = MaterialId.gt6Modern("pyrolusite");
        MaterialId osmium = MaterialId.gt6Modern("osmium");
        MaterialId osmiumElemental = MaterialId.gt6Modern("osmium_elemental");

        assertEquals(calcite, CatalogMaterialBindings.catalogId(calciumCarbonate));
        assertEquals(calciumCarbonate, CatalogMaterialBindings.registryId(calcite));
        assertEquals(pyrolusite, CatalogMaterialBindings.catalogId(manganeseDioxide));
        assertEquals(manganeseDioxide, CatalogMaterialBindings.registryId(pyrolusite));
        assertEquals(osmiumElemental, CatalogMaterialBindings.catalogId(osmium));
        assertEquals(osmium, CatalogMaterialBindings.registryId(osmiumElemental));

        assertFalse(CatalogMaterialBindings.catalogId(manganeseDioxide)
            .equals(MaterialId.gt6Modern("manganese")));
        MaterialId manganese = MaterialId.gt6Modern("manganese");
        assertEquals(manganese, CatalogMaterialBindings.catalogId(manganese));
        assertEquals(manganese, CatalogMaterialBindings.registryId(manganese));

        assertTrue(CatalogMaterialBindings.vanillaItem(
            MaterialId.parse("minecraft:iron"), "ingot").isEmpty());
        assertTrue(CatalogMaterialBindings.vanillaItem(COPPER, "ingot").isEmpty());
    }

    @Test
    void vanillaProviderPairs() {
        assertEquals(NamespacedId.parse("minecraft:gold_ingot"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("gold"), "ingot").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:iron_ingot"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("iron"), "ingot").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:sugar"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("sugar"), "dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:bone_meal"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("bone"), "dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:redstone"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("redstone"), "dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:gunpowder"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("gunpowder"), "dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:glowstone_dust"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("glowstone"), "dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
            CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("blaze"), "dust_tiny").orElseThrow());

        var resolved = CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("gold"), "ingot", 3).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:gold_ingot"), resolved.itemId());
        assertEquals(3L, resolved.itemCount());

        var fromFood = FoodMaterialItems.resolve(
            MaterialId.gt6Modern("gold"), "ingot", 3).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:gold_ingot"), fromFood.itemId());
        assertEquals(3L, fromFood.itemCount());
    }

    @Test
    void blazeTinyDustCanonicalProviderMatches() {
        MaterialId blaze = MaterialId.gt6Modern("blaze");
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
            CatalogMaterialBindings.vanillaItem(blaze, "tiny_dust").orElseThrow());
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
            CatalogMaterialBindings.vanillaItem(blaze, "dust_tiny").orElseThrow());
        assertTrue(CatalogMaterialBindings.vanillaItem(blaze, "dust").isEmpty());
        assertTrue(CatalogMaterialBindings.vanillaItem(blaze, "dust_small").isEmpty());
    }

    @Test
    void nonpositiveCountRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> CatalogRecipeFormResolver.resolve(COPPER, "dust_small", 0));
        assertThrows(IllegalArgumentException.class,
            () -> CatalogRecipeFormResolver.resolve(COPPER, "dust_small", -1));
    }

    @Test
    void pureDescriptorCopperAliasesMatch() {
        Optional<RecipeItemSelector> viaRegistry = CatalogRecipeFormResolver.resolveInputSelector(
            COPPER, "small_dust", 1);
        Optional<RecipeItemSelector> viaCanonical = CatalogRecipeFormResolver.resolveInputSelector(
            COPPER, "dust_small", 1);
        assertTrue(viaRegistry.isPresent());
        assertEquals(viaRegistry, viaCanonical);

        Optional<RecipeItemSelector> tinyRegistry = CatalogRecipeFormResolver.resolveInputSelector(
            COPPER, "tiny_dust", 1);
        Optional<RecipeItemSelector> tinyCanonical = CatalogRecipeFormResolver.resolveInputSelector(
            COPPER, "dust_tiny", 1);
        assertTrue(tinyRegistry.isPresent());
        assertEquals(tinyRegistry, tinyCanonical);
    }

    @Test
    void catalogMaterialSelectorCanonicalizationAndMatching() {
        RecipeItemSelector.CatalogMaterial canonical =
            new RecipeItemSelector.CatalogMaterial(COPPER, "small_dust");
        assertTrue(canonical.matches(CatalogRecipeFormResolver.resolve(
            COPPER, "dust_small", 1).orElseThrow()));
        assertEquals("dust_small", canonical.formPath());

        RecipeItemSelector.CatalogMaterial tiny =
            new RecipeItemSelector.CatalogMaterial(COPPER, "tiny_dust");
        assertEquals("dust_tiny", tiny.formPath());
        assertTrue(tiny.matches(CatalogRecipeFormResolver.resolve(
            COPPER, "dust_tiny", 1).orElseThrow()));

        var stack = CatalogRecipeFormResolver.resolve(COPPER, "dust_small", 1).orElseThrow();
        RecipeItemSelector.CatalogMaterial wrongForm =
            new RecipeItemSelector.CatalogMaterial(COPPER, "dust");
        assertFalse(wrongForm.matches(stack));

        var tinStack = CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("tin"), "dust_small", 1).orElseThrow();
        assertFalse(canonical.matches(tinStack));
    }

    @Test
    void chemicalSelectorUsesCanonicalId() {
        MaterialId manganeseDioxide = MaterialId.gt6Modern("manganese_dioxide");
        Optional<RecipeItemSelector> selector = CatalogRecipeFormResolver.resolveInputSelector(
            manganeseDioxide, "dust", 1);
        assertTrue(selector.isPresent());
        RecipeItemSelector.Material material = assertInstanceOf(
            RecipeItemSelector.Material.class, selector.orElseThrow());
        assertEquals(MaterialId.gt6Modern("pyrolusite"), material.variant().materialId());

        RecipeItemSelector.CatalogMaterial catalog =
            new RecipeItemSelector.CatalogMaterial(manganeseDioxide, "dust");
        assertEquals(MaterialId.gt6Modern("pyrolusite"), catalog.materialId());
        assertTrue(catalog.matches(CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("pyrolusite"), "dust", 1).orElseThrow()));
    }

    @Test
    void requireRegistrySupportedPasses() {
        CatalogMaterialBindings.requireRegistrySupported(
            StarterMaterials.createRegistry(),
            MaterialCatalog.loadDefault(),
            CompleteContentCatalog.loadDefault());
    }

    @Test
    void runtimeRegistrySize() {
        assertEquals(258, StarterMaterials.createRegistry().size());
    }

    @Test
    void resolveInputSelectorCopperSmallDustVariant() {
        RecipeItemSelector selector = CatalogRecipeFormResolver.resolveInputSelector(
            COPPER, "dust_small", 1).orElseThrow();
        RecipeItemSelector.Material material = assertInstanceOf(
            RecipeItemSelector.Material.class, selector);
        assertEquals(StarterMaterialForms.SMALL_DUST.id(), material.variant().form().id());
    }
}
