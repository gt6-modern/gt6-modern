// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Canonical pyrolusite wins, explicit calcite/osmium fallback still resolves. */
class CanonicalPyrolusiteResolutionTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final MaterialId PYROLUSITE = MaterialId.gt6Modern("pyrolusite");
    private static final MaterialId MANGANESE_DIOXIDE = MaterialId.gt6Modern("manganese_dioxide");
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");
    private static final MaterialId CALCIUM_CARBONATE = MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId OSMIUM_ELEMENTAL = MaterialId.gt6Modern("osmium_elemental");
    private static final MaterialId OSMIUM = MaterialId.gt6Modern("osmium");

    @Test
    void canonicalPyrolusiteStackResolvesForOreForms() {
        assertPyrolusiteIdentity(PYROLUSITE, PYROLUSITE, "ore", StarterMaterialForms.ORE.id());
        assertPyrolusiteIdentity(PYROLUSITE, PYROLUSITE, "crushed", StarterMaterialForms.CRUSHED.id());
        assertPyrolusiteIdentity(PYROLUSITE, PYROLUSITE, "dust", StarterMaterialForms.DUST.id());
    }

    @Test
    void savedManganeseDioxideGenericStackResolvesToCanonicalPyrolusite() {
        assertPyrolusiteIdentity(MANGANESE_DIOXIDE, MANGANESE_DIOXIDE,
            "ore", StarterMaterialForms.ORE.id());
        assertPyrolusiteIdentity(MANGANESE_DIOXIDE, MANGANESE_DIOXIDE,
            "crushed", StarterMaterialForms.CRUSHED.id());
        assertPyrolusiteIdentity(MANGANESE_DIOXIDE, MANGANESE_DIOXIDE,
            "dust", StarterMaterialForms.DUST.id());
    }

    private static void assertPyrolusiteIdentity(
            MaterialId sourceMaterial,
            MaterialId rawComponentMaterial,
            String formPath,
            MaterialFormId expectedForm) {
        ItemStack source = MaterialFormStacks.create(sourceMaterial, formPath, 2);
        assertFalse(source.isEmpty());
        source.set(Gt6DataComponents.MATERIAL_ID.get(), rawComponentMaterial.toString());

        ItemStack saved = saveAndParse(source);
        assertEquals(rawComponentMaterial.toString(), saved.get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(2, saved.getCount());

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        var variant = adapter.toCoreInput(saved).orElseThrow().variant();
        assertEquals(PYROLUSITE, variant.materialId());
        assertEquals(expectedForm, variant.formId());
        assertEquals(2, adapter.toCoreInput(saved).orElseThrow().itemCount());
        assertEquals(rawComponentMaterial.toString(), saved.get(Gt6DataComponents.MATERIAL_ID.get()));

        RecipeItemStack encoded = adapter.toRecipeInput(saved, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();
        assertEquals(PYROLUSITE, encoded.materialForm().orElseThrow().materialId());
        assertEquals(expectedForm, encoded.materialForm().orElseThrow().formId());
        assertEquals(2, encoded.itemCount());
        assertEquals(MaterialFormKeys.quotedMaterialId(rawComponentMaterial),
            encoded.components().get(MaterialFormKeys.materialIdComponent()));

        assertResolvedMaterialTags(variant);
        RecipeItemSelector resolvedSelector = CatalogRecipeFormResolver
            .resolveInputSelector(sourceMaterial, formPath, 2).orElseThrow();
        assertTrue(resolvedSelector.matches(encoded));
        assertTrue(new RecipeItemSelector.CatalogMaterial(PYROLUSITE, formPath).matches(encoded));

        ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) REGISTRIES);
        assertSame(source.getItem(), restored.getItem());
        assertEquals(saved.getComponents(), restored.getComponents());
        assertEquals(2, restored.getCount());
        assertEquals(rawComponentMaterial.toString(), restored.get(Gt6DataComponents.MATERIAL_ID.get()));
    }

    private static void assertResolvedMaterialTags(MaterialFormVariant variant) {
        assertTrue(variant.material().hasTag(MaterialTags.ORE_FORMS));
        assertTrue(variant.material().hasTag(MaterialTags.ORE_PROCESSING));
    }

    @Test
    void explicitCalciumAndOsmiumFallbackResolveInDust() {
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();

        assertAliasFallback(adapter, CALCITE, CALCIUM_CARBONATE, CALCIUM_CARBONATE);
        assertAliasFallback(adapter, CALCITE, CALCIUM_CARBONATE, CALCITE);
        assertAliasFallback(adapter, OSMIUM_ELEMENTAL, OSMIUM, OSMIUM);
        assertAliasFallback(adapter, OSMIUM_ELEMENTAL, OSMIUM, OSMIUM_ELEMENTAL);
    }

    private static void assertAliasFallback(
            ItemStackRecipeAdapter adapter,
            MaterialId canonical,
            MaterialId alias,
            MaterialId rawComponentMaterial) {
        assertEquals(alias, CatalogMaterialBindings.registryId(canonical));

        ItemStack source = MaterialFormStacks.create(canonical, "dust", 1);
        assertFalse(source.isEmpty());
        source.set(Gt6DataComponents.MATERIAL_ID.get(), rawComponentMaterial.toString());
        ItemStack saved = saveAndParse(source);
        assertEquals(rawComponentMaterial.toString(), saved.get(Gt6DataComponents.MATERIAL_ID.get()));

        var variant = adapter.toCoreInput(saved).orElseThrow().variant();
        assertEquals(alias, variant.materialId());
        assertEquals(StarterMaterialForms.DUST.id(), variant.formId());

        RecipeItemStack encoded = adapter.toRecipeInput(saved, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();
        assertEquals(alias, encoded.materialForm().orElseThrow().materialId());
        assertEquals(StarterMaterialForms.DUST.id(), encoded.materialForm().orElseThrow().formId());
        assertEquals(MaterialFormKeys.quotedMaterialId(rawComponentMaterial),
            encoded.components().get(MaterialFormKeys.materialIdComponent()));
        assertTrue(new RecipeItemSelector.CatalogMaterial(canonical, "dust").matches(encoded));
        assertTrue(CatalogRecipeFormResolver.resolveInputSelector(canonical, "dust", 1)
            .orElseThrow().matches(encoded));
    }

    @Test
    void malformedOrUnsupportedFormBlockMaterialRejects() {
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();

        ItemStack missing = MaterialFormStacks.create(PYROLUSITE, "ore", 1);
        missing.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertTrue(adapter.toCoreInput(missing).isEmpty());

        ItemStack malformed = MaterialFormStacks.create(PYROLUSITE, "ore", 1);
        malformed.set(Gt6DataComponents.MATERIAL_ID.get(), "not a material id");
        assertTrue(adapter.toCoreInput(malformed).isEmpty());

        ItemStack unknown = MaterialFormStacks.create(PYROLUSITE, "ore", 1);
        unknown.set(Gt6DataComponents.MATERIAL_ID.get(),
            MaterialId.gt6Modern("not_a_material").toString());
        assertTrue(adapter.toCoreInput(unknown).isEmpty());

        ItemStack unsupported = MaterialFormStacks.create(PYROLUSITE, "ore", 1);
        unsupported.set(Gt6DataComponents.MATERIAL_ID.get(),
            MaterialId.gt6Modern("aluminium").toString());
        assertTrue(adapter.toCoreInput(unsupported).isEmpty());
    }

    private static ItemStack saveAndParse(ItemStack stack) {
        net.minecraft.nbt.Tag saved = stack.save((HolderLookup.Provider) REGISTRIES);
        return ItemStack.parse((HolderLookup.Provider) REGISTRIES, saved).orElseThrow();
    }

    @Test
    void rawManganeseDioxideComponentStillMatchesCatalogSelector() {
        ItemStack source = MaterialFormStacks.create(MANGANESE_DIOXIDE, "dust", 1);
        source.set(Gt6DataComponents.MATERIAL_ID.get(), MANGANESE_DIOXIDE.toString());
        RecipeItemStack encoded = new ItemStackRecipeAdapter()
            .toRecipeInput(source, (HolderLookup.Provider) REGISTRIES).orElseThrow();

        assertTrue(new RecipeItemSelector.CatalogMaterial(PYROLUSITE, "dust").matches(encoded));
        assertEquals(MaterialFormKeys.quotedMaterialId(MANGANESE_DIOXIDE),
            encoded.components().get(MaterialFormKeys.materialIdComponent()));
    }
}
