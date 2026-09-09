// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.data.StandaloneMetaItemTextures;

/** Only replaces the equipped texture; existing armor gameplay properties remain unchanged. */
public final class CatalogHazmatArmorItem extends ArmorItem {
    private static final ResourceLocation EMPTY_OVERLAY = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "textures/item/legacy/tool/iconsets/void.png"
    );
    private final ResourceLocation equippedTexture;

    public CatalogHazmatArmorItem(String legacyIdentity, Type type, Properties properties) {
        super(ArmorMaterials.LEATHER, type, properties);
        String inventory = StandaloneMetaItemTextures.base(legacyIdentity).orElseThrow().getPath();
        equippedTexture = ResourceLocation.fromNamespaceAndPath("gt6modern",
            "textures/armor/legacy/" + inventory.substring("item/legacy/armor/".length()) + ".png");
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
            ArmorMaterial.Layer layer, boolean innerModel) {
        // The retained LEATHER material has a second leather trim layer.
        // Legacy hazmat already supplies its complete slot-specific texture.
        return layer.texture(innerModel).getPath().endsWith("_overlay.png") ? EMPTY_OVERLAY : equippedTexture;
    }
}
