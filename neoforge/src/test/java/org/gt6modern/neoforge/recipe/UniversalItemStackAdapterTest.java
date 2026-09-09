// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalItemStackAdapterTest {
    @Test
    void arbitraryVanillaItemRoundTripsAddedAndRemovedDefaultComponents() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        ItemStack original = new ItemStack(Items.APPLE, 3);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("Preserved food"));
        original.remove(DataComponents.FOOD);
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(original, registries).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:apple"), input.itemId());
        assertEquals(3, input.itemCount());
        assertTrue(input.materialForm().isEmpty());
        assertTrue(input.componentPatch().removed().contains(NamespacedId.parse("minecraft:food")));
        assertFalse(input.components().containsKey(NamespacedId.parse("minecraft:food")));
        ItemStack restored = adapter.toMinecraftOutput(input, registries);
        assertTrue(ItemStack.isSameItemSameComponents(original, restored));
        assertEquals(3, restored.getCount());
    }
}
