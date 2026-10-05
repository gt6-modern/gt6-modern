// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;

class CatalogRecipeFormResolverTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final Object[][] VANILLA_PROVIDERS = {
        {"gt6modern:bone", "dust", Items.BONE_MEAL},
        {"gt6modern:redstone", "dust", Items.REDSTONE},
        {"gt6modern:glowstone", "dust", Items.GLOWSTONE_DUST},
        {"gt6modern:iron", "ingot", Items.IRON_INGOT},
        {"gt6modern:gold", "ingot", Items.GOLD_INGOT}
    };

    @Test
    void vanillaProvidersResolveAndRestoreTheirActualItems() {
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        for (Object[] provider : VANILLA_PROVIDERS) {
            MaterialId material = MaterialId.parse((String) provider[0]);
            String form = (String) provider[1];
            net.minecraft.world.item.Item expectedItem = (net.minecraft.world.item.Item) provider[2];

            RecipeItemStack resolved = CatalogRecipeFormResolver.resolve(material, form, 3).orElseThrow();
            assertEquals(3, resolved.itemCount());

            ItemStack restored = adapter.toMinecraftOutput(resolved, REGISTRIES);
            assertEquals(3, restored.getCount());
            assertFalse(restored.isEmpty());
            assertSame(expectedItem, restored.getItem());

            RecipeItemStack reEncoded = adapter.toRecipeInput(restored, REGISTRIES).orElseThrow();
            assertEquals(3, reEncoded.itemCount());

            RecipeItemSelector selector = CatalogRecipeFormResolver
                .resolveInputSelector(material, form, 3).orElseThrow();
            assertTrue(selector.matches(reEncoded));

            assertEquals(reEncoded, adapter.toRecipeInput(
                adapter.toMinecraftOutput(reEncoded, REGISTRIES), REGISTRIES).orElseThrow());
        }
    }

    @Test
    void unrelatedStickHasNoMaterialFormAndForgedGenericFailsClosed() {
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();

        ItemStack valid = MaterialFormStacks.create(
            MaterialId.gt6Modern("copper"), "ingot", 1);
        assertFalse(valid.isEmpty());
        ItemStack forged = new ItemStack(valid.getItem());
        forged.set(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get(),
            MaterialId.gt6Modern("iron").toString());
        assertTrue(adapter.toRecipeInput(forged, REGISTRIES).orElseThrow()
            .materialForm().isEmpty());

        ItemStack forgedStick = new ItemStack(Items.STICK);
        forgedStick.set(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get(),
            MaterialId.gt6Modern("iron").toString());
        assertTrue(adapter.toRecipeInput(forgedStick, REGISTRIES).orElseThrow()
            .materialForm().isEmpty());
    }
}
