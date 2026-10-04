// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

final class MaterialRecipeAdapterTestSupport {
    private MaterialRecipeAdapterTestSupport() {
    }

    static void assertAliasResolution(MaterialId runtimeId, RegistryAccess registries) {
        MaterialId canonical = CatalogMaterialBindings.catalogId(runtimeId);
        MaterialId resolved = CatalogMaterialBindings.registryLookupId(
            canonical, StarterMaterials.createRegistry());
        ItemStack source = MaterialFormStacks.create(runtimeId, "dust", 1);
        assertTrue(!source.isEmpty());

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack encoded = adapter.toRecipeInput(source, (HolderLookup.Provider) registries)
            .orElseThrow();

        assertEquals(resolved, encoded.materialForm().orElseThrow().materialId());
        assertEquals(runtimeId, CatalogMaterialBindings.registryId(canonical));

        RecipeItemSelector.CatalogMaterial selector =
            new RecipeItemSelector.CatalogMaterial(runtimeId, "dust");
        assertEquals(canonical, selector.materialId());
        assertTrue(selector.matches(encoded));

        ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) registries);
        assertSame(source.getItem(), restored.getItem());
        assertEquals(1, restored.getCount());
        assertEquals(canonical.toString(), restored.get(
            org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get()));
    }

    static void assertSavedOldAliasResolution(MaterialId runtimeId, RegistryAccess registries) {
        MaterialId canonical = CatalogMaterialBindings.catalogId(runtimeId);
        MaterialId resolved = CatalogMaterialBindings.registryLookupId(
            canonical, StarterMaterials.createRegistry());
        assertEquals(runtimeId, CatalogMaterialBindings.registryId(canonical));

        ItemStack source = MaterialFormStacks.create(runtimeId, "dust", 3);
        assertTrue(!source.isEmpty());
        source.set(Gt6DataComponents.MATERIAL_ID.get(), runtimeId.toString());
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Legacy Alias Dust"));
        source.remove(DataComponents.RARITY);

        net.minecraft.nbt.Tag saved = source.save((HolderLookup.Provider) registries);
        ItemStack parsed = ItemStack.parse((HolderLookup.Provider) registries, saved).orElseThrow();
        assertEquals(runtimeId.toString(), parsed.get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(source.getComponents(), parsed.getComponents());
        assertEquals(3, parsed.getCount());

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        var variant = adapter.toCoreInput(parsed).orElseThrow().variant();
        assertEquals(resolved, variant.materialId());
        assertEquals(StarterMaterialForms.DUST.id(), variant.formId());
        assertEquals(3, adapter.toCoreInput(parsed).orElseThrow().itemCount());

        RecipeItemStack encoded = adapter.toRecipeInput(parsed, (HolderLookup.Provider) registries)
            .orElseThrow();
        assertEquals(resolved, encoded.materialForm().orElseThrow().materialId());
        assertEquals(StarterMaterialForms.DUST.id(), encoded.materialForm().orElseThrow().formId());
        assertEquals(3, encoded.itemCount());

        assertTrue(new RecipeItemSelector.Material(variant).matches(encoded));
        assertTrue(new RecipeItemSelector.CatalogMaterial(runtimeId, "dust").matches(encoded));

        ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) registries);
        assertSame(parsed.getItem(), restored.getItem());
        assertEquals(3, restored.getCount());
        assertEquals(parsed.getComponents(), restored.getComponents());
        assertEquals(runtimeId.toString(), restored.get(Gt6DataComponents.MATERIAL_ID.get()));

        net.minecraft.nbt.Tag resaved = restored.save((HolderLookup.Provider) registries);
        ItemStack reparsed = ItemStack.parse((HolderLookup.Provider) registries, resaved).orElseThrow();
        assertEquals(restored.getComponents(), reparsed.getComponents());
        assertEquals(runtimeId.toString(), reparsed.get(Gt6DataComponents.MATERIAL_ID.get()));
    }
}
