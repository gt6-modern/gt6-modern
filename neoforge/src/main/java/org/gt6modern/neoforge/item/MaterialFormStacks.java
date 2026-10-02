// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Validated construction and inspection boundary for component-backed material forms. */
public final class MaterialFormStacks {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private MaterialFormStacks() {
    }

    public static ItemStack create(MaterialId materialId, String formPath, int count) {
        Objects.requireNonNull(materialId, "materialId");
        if (!CATALOG.supports(materialId, formPath)) {
            throw new IllegalArgumentException("Unsupported material/form variant: " + materialId + "/" + formPath);
        }
        NamespacedId formItem = MaterialFormKeys.formItemId(formPath);
        ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath(formItem.namespace(), formItem.path());
        Item item = Gt6Items.catalogFormItems().get(itemId).get();
        ItemStack stack = new ItemStack(item, count);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), materialId.toString());
        return stack;
    }

    public static MaterialId material(ItemStack stack) {
        String value = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (value == null) throw new IllegalArgumentException("Material-form stack has no material identity");
        return MaterialId.parse(value);
    }
}
