// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.neoforge.item.MaterialFormStacks;

final class MaterialRecipeAdapterTestSupport {
    private MaterialRecipeAdapterTestSupport() {
    }

    static void assertAliasResolution(MaterialId runtimeId, RegistryAccess registries) {
        MaterialId canonical = CatalogMaterialBindings.catalogId(runtimeId);
        ItemStack source = MaterialFormStacks.create(runtimeId, "dust", 1);
        assertTrue(!source.isEmpty());

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack encoded = adapter.toRecipeInput(source, (HolderLookup.Provider) registries)
            .orElseThrow();

        assertEquals(runtimeId, encoded.materialForm().orElseThrow().materialId());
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
}
