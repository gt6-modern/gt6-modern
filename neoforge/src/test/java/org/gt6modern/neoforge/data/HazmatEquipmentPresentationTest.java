// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class HazmatEquipmentPresentationTest {
    @Test
    void alreadyColoredSourceSuitIsNotMultipliedByVanillaLeatherBrown() {
        var item = Gt6Items.catalogStandaloneItems().get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "standalone_armor_hazmat_biochemgas_head"
        )).get();
        var stack = new ItemStack(item);
        var extensions = net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(stack);
        // NeoForge's actual armor path gates default leather dye by DYEABLE,
        // not merely by ArmorMaterials.LEATHER. Do not manufacture a brown fallback.
        assertEquals(false, stack.is(net.minecraft.tags.ItemTags.DYEABLE));
        int fallback = extensions.getDefaultDyeColor(stack);
        assertEquals(0xffffffff, fallback);
        assertEquals(0xffffffff, extensions.getArmorLayerTintColor(stack, null,
            ArmorMaterials.LEATHER.value().layers().getFirst(), 0, fallback));
    }

    @Test
    void equippedHazmatUsesItsSourceSuitTextureInsteadOfLeather() {
        var item = Gt6Items.catalogStandaloneItems().get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "standalone_armor_hazmat_biochemgas_head"
        )).get();
        var layer = ArmorMaterials.LEATHER.value().layers().getFirst();
        assertEquals(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "textures/armor/legacy/hazard_biochemgas/0.png"
        ), item.getArmorTexture(new ItemStack(item), null, EquipmentSlot.HEAD, layer, false));
    }
}
