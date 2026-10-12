// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.neoforge.data.CompleteMaterialAppearance;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class ItemPipelineEndpointColorTest {
    @Test void actualClientColorRegistrationsTintOnlyEndpointMaterialLayer() throws Exception {
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        invokeCallbacks(new RegisterColorHandlersEvent.Block(blocks));
        invokeCallbacks(new RegisterColorHandlersEvent.Item(items, blocks));
        var endpoint = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/10060")).get();
        var stack = new ItemStack(endpoint);
        int expected = CompleteMaterialAppearance.display(MaterialId.gt6Modern("platinum")).argb();
        assertEquals(expected, Gt6Client.itemPipelineTint(0));
        assertEquals(-1, Gt6Client.itemPipelineTint(1));
        assertNotEquals(-1, expected, "Source platinum appearance must not be white default");
        assertAll(() -> assertEquals(expected, blocks.getColor(endpoint.defaultBlockState(), null, BlockPos.ZERO, 0)),
            () -> assertEquals(expected, items.getColor(stack, 0)),
            () -> assertEquals(-1, blocks.getColor(endpoint.defaultBlockState(), null, BlockPos.ZERO, 1)),
            () -> assertEquals(-1, items.getColor(stack, 1)));
    }
    private static <T> T construct(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }
    private static void invokeCallbacks(Object event) throws Exception {
        for (var method : Gt6Client.class.getDeclaredMethods()) {
            if (method.getParameterCount() == 1 && method.getParameterTypes()[0] == event.getClass()) {
                method.setAccessible(true);
                method.invoke(null, event);
            }
        }
    }
}
