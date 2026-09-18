// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Necessary Extruder fallback: BlockStones.BRICK(3), not its STONE(0) worldgen identity. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class BasaltBrickContent {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("gt6modern", "basalt_bricks");
    public static final String LEGACY_ID = "gt.stone.basalt";
    public static final int LEGACY_META = 3;
    private BasaltBrickContent() { }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> helper.register(ID,
            new Block(BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE))));
        event.register(Registries.ITEM, helper -> helper.register(ID,
            new BlockItem(BuiltInRegistries.BLOCK.get(ID), new Item.Properties())));
    }
}
