// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class OreDictionaryWoodNativeDomainTest {
    @Test
    void nativeCraftingProbeRetainsMaterialAndBlockStateComponents() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:planks"));
        assertTrue(item != Items.AIR, "GT planks carrier is registered");
        var probed = new ItemStack(item, 3);
        probed.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:wood");
        probed.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", "9")));

        var projected = OreDictionaryWoodNativeDomain.core(probed, registries);
        var restored = new ItemStackRecipeAdapter().toMinecraftOutput(projected, registries);

        assertTrue(ItemStack.isSameItemSameComponents(probed, restored));
    }
}
