// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Restore normal1031 block dispatch for source-supported secondary-use clicks. */
@EventBusSubscriber(modid = "gt6modern")
public final class RetrieverToolRoutingEvents {
    private RetrieverToolRoutingEvents() { }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !event.getUseBlock().isDefault()) return;
        var player = event.getEntity();
        if (!player.isSecondaryUseActive() || player.getItemInHand(event.getHand()).isEmpty()) return;
        var level = event.getLevel(); var pos = event.getPos();
        if (!event.getHitVec().getBlockPos().equals(pos) || !level.hasChunkAt(pos)) return;
        var owner = level.getBlockEntity(pos);
        if (!(owner instanceof SideAttachmentHost host) || !ConveyorCoverHosts.isItemPipe(owner)
                || owner.isRemoved() || owner.getLevel() != level
                || level instanceof ServerLevel server && !ConveyorCoverHosts.current(server, owner)
                || owner instanceof BrassItemPipeBlockEntity brass && brass.hasUnreadableRetrieverSnapshot()
                || owner instanceof CatalogTransportBlockEntity catalog && catalog.hasUnreadableRetrieverSnapshot()) return;
        var installed = host.attachments().attachment(AttachmentDirections.attachmentSide(event.getHitVec().getDirection())).orElse(null);
        if (installed == null || !RetrieverCoverState.isRetriever(installed.id())) return;
        // Existing paid interactions still check authority, reach, permission, identity,
        // available tool work and sample validity. No state or inventory changes here.
        event.setUseBlock(TriState.TRUE);
    }
}
