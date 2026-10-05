// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Placeable form container; placed material identity is copied into its BlockEntity. */
public final class MaterialFormBlockItem extends BlockItem {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();
    private final FormCatalogEntry form;

    public MaterialFormBlockItem(Block block, FormCatalogEntry form, Properties properties) {
        super(block, properties.stacksTo(form.stackSize()));
        this.form = Objects.requireNonNull(form, "form");
    }

    public FormCatalogEntry form() {
        return form;
    }

    @Override
    public Component getName(ItemStack stack) {
        String encodedMaterial = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (encodedMaterial == null) {
            return Component.translatable("block.gt6modern." + form.registryPath());
        }
        try {
            MaterialId materialId = MaterialFormStacks.material(stack);
            if (!CATALOG.supports(materialId, form.path())) {
                return Component.translatable("item.gt6modern.invalid_material_form");
            }
            return Component.translatable(
                "form.gt6modern." + form.path(),
                Component.translatable(MaterialFormItem.materialTranslationKey(materialId))
            );
        } catch (IllegalArgumentException exception) {
            return Component.translatable("item.gt6modern.invalid_material_form");
        }
    }
}
