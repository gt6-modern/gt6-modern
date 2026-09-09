// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.block.CatalogMaterialFormBlockEntity;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Real color-handler entry points; overlays never inherit material color. */
public final class MaterialFormTint {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private MaterialFormTint() {
    }

    public static int item(ItemStack stack, int layer) {
        if (layer != 0) return -1;
        String form = stack.getItem() instanceof MaterialFormItem item ? item.form().path()
            : stack.getItem() instanceof MaterialFormBlockItem block ? block.form().path() : null;
        return color(stack.get(Gt6DataComponents.MATERIAL_ID.get()), form);
    }

    public static int block(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int layer) {
        if (layer != 0 || level == null || pos == null) return -1;
        if (!(level.getBlockEntity(pos) instanceof CatalogMaterialFormBlockEntity entity)) return -1;
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return color(entity.materialId(), path.startsWith("form_") ? path.substring(5) : null);
    }

    private static int color(@Nullable String encoded, @Nullable String form) {
        if (encoded == null || form == null) return -1;
        MaterialId material;
        try {
            material = MaterialId.parse(encoded);
        } catch (IllegalArgumentException malformed) {
            return -1;
        }
        if (!CATALOG.supports(material, form)) return -1;
        return CompleteMaterialAppearance.require(material).argb();
    }
}
