// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Enables the existing block interaction chain for sneaking tool clicks on
 * mass storage blocks. Only marks the block route as allowed; never mutates
 * state or charges anything here.
 */
@EventBusSubscriber(modid = "gt6modern")
public final class MassStorageToolRoutingEvents {
    private MassStorageToolRoutingEvents() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) {
            return;
        }
        if (!event.getUseBlock().isDefault()) {
            return;
        }
        var player = event.getEntity();
        if (!player.isSecondaryUseActive()) {
            return;
        }
        if (!MassStorageToolInteractions.supportsT1(player.getItemInHand(event.getHand()))) {
            return;
        }
        var level = event.getLevel();
        if (!(level.getBlockEntity(event.getPos()) instanceof MachineBlockEntity machine)
            || machine.massStorage() == null) {
            return;
        }
        event.setUseBlock(TriState.TRUE);
    }
}
