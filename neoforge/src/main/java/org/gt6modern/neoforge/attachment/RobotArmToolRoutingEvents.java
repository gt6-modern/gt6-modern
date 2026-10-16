// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.gt6modern.core.attachment.RobotArmCoverProfile;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Only enables the normal paid block route for the source sneak-screwdriver decrement. */
@EventBusSubscriber(modid = "gt6modern")
public final class RobotArmToolRoutingEvents {
    private RobotArmToolRoutingEvents() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !event.getUseBlock().isDefault()) return;
        var player = event.getEntity();
        if (!player.isSecondaryUseActive()
                || !ToolItemStateAdapter.supportsAction(player.getItemInHand(event.getHand()), "screwdriver")) return;
        var level = event.getLevel();
        var pos = event.getPos();
        if (!event.getHitVec().getBlockPos().equals(pos) || !level.hasChunkAt(pos)) return;
        var owner = level.getBlockEntity(pos);
        if (!(owner instanceof SideAttachmentHost host) || !RobotArmCoverHosts.supports(owner)
                || owner.isRemoved() || owner.getLevel() != level
                || level instanceof ServerLevel server && !ConveyorCoverHosts.current(server, owner)) return;
        var installed = host.attachments().attachment(AttachmentDirections.attachmentSide(event.getHitVec().getDirection())).orElse(null);
        if (installed == null || RobotArmCoverProfile.find(installed.id()).isEmpty()) return;
        // Existing SideAttachmentInteractions still validates player permission, identity,
        // remaining durability, and commits configuration/payment together. No mutation here.
        event.setUseBlock(TriState.TRUE);
    }
}
