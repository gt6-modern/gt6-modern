// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Validated construction and inspection boundary for component-backed material forms. */
public final class MaterialFormStacks {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private MaterialFormStacks() {
    }

    public static ItemStack create(MaterialId materialId, String formPath, int count) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(formPath, "formPath");
        MaterialId catalogMaterial = org.gt6modern.core.content.CatalogMaterialBindings.catalogId(materialId);
        String catalogForm = org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(formPath);
        if (!CATALOG.supports(catalogMaterial, catalogForm)) {
            throw new IllegalArgumentException("Unsupported material/form variant: " + materialId + "/" + formPath);
        }
        ResourceLocation itemId = ResourceLocation.parse(org.gt6modern.core.content.MaterialFormKeys.formItemId(catalogForm).toString());
        Item item = Gt6Items.catalogFormItems().get(itemId).get();
        ItemStack stack = new ItemStack(item, count);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), catalogMaterial.toString());
        return stack;
    }

    /**
     * Semantic read of the stored material identity: parses the namespaced
     * component and maps it to the canonical catalog material through
     * {@link org.gt6modern.core.content.CatalogMaterialBindings}. Does not
     * mutate the source component; raw access remains
     * {@code stack.get(Gt6DataComponents.MATERIAL_ID.get())}.
     */
    public static MaterialId material(ItemStack stack) {
        String value = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (value == null) throw new IllegalArgumentException("Material-form stack has no material identity");
        return org.gt6modern.core.content.CatalogMaterialBindings.catalogId(MaterialId.parse(value));
    }
}
