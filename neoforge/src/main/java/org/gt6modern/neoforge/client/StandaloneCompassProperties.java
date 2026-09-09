// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.data.StandaloneCompassFrame;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Legacy compass needles observe the local viewer, never mutate an ItemStack. */
final class StandaloneCompassProperties {
    private StandaloneCompassProperties() { }

    static void register() {
        for (int metadata = 11000; metadata <= 11004; metadata++) {
            int identity = metadata;
            var item = Gt6Items.catalogStandaloneItems().get(ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "standalone_multi_item_random_tools_" + metadata)).get();
            ItemProperties.register(item, ResourceLocation.fromNamespaceAndPath("gt6modern", "compass_frame"),
                (stack, level, entity, seed) -> {
                    var player = Minecraft.getInstance().player;
                    var world = level != null ? level : Minecraft.getInstance().level;
                    if (player == null || world == null) return 0;
                    BlockPos target = identity == 11002 ? world.getSharedSpawnPos()
                        : identity == 11004 ? player.getLastDeathLocation().map(position -> position.pos()).orElse(null) : null;
                    return StandaloneCompassFrame.frame(identity, player.getYRot(), player.getX(), player.getZ(),
                        target == null ? null : target.getX(), target == null ? null : target.getZ(),
                        world.getGameTime()) / 16.0F;
                });
        }
    }
}
