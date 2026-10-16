// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.attachment.DrainCoverProfile;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** The two owned pipe families, with no capability discovery or arbitrary handler rollback. */
public final class DrainCoverHosts {
    private DrainCoverHosts() { }
    public interface OwnedCredit extends AutoCloseable {
        int fill(FluidStack offered, boolean requireFull);
        boolean commit();
        /** Uncommitted credit was only reserved; closing discards it without mutation or callbacks. */
        @Override void close();
    }
    public static boolean supports(BlockEntity owner) {
        return owner instanceof BronzeFluidPipeBlockEntity
            || owner instanceof CatalogTransportBlockEntity pipe && pipe.definition().kind() == TransportKind.FLUID_PIPE;
    }
    public static boolean hasDrain(SideAttachmentHost host) {
        for (Direction side : Direction.values()) if (hasDrain(host, side)) return true;
        return false;
    }
    public static boolean hasDrain(SideAttachmentHost host, Direction side) {
        return side != null && host.attachments().attachment(AttachmentDirections.attachmentSide(side))
            .filter(a -> DrainCoverProfile.find(a.id()).isPresent()).isPresent();
    }
    public static boolean current(ServerLevel level, BlockEntity owner) {
        return supports(owner) && PumpCoverHosts.current(level, owner)
            && !PressureValveCoverHosts.unreadable(owner)
            && (!(owner instanceof CatalogTransportBlockEntity pipe) || !pipe.hasUnreadableRetrieverSnapshot());
    }
    public static boolean active(BlockEntity owner, Direction coverFace) {
        return owner != null && owner.getLevel() instanceof ServerLevel level && current(level, owner)
            && owner instanceof SideAttachmentHost host && hasDrain(host, coverFace)
            && host.canInstallAttachment(AttachmentDirections.attachmentSide(coverFace))
            && !host.attachments().hostState().stopped();
    }
    public static OwnedCredit openTarget(BlockEntity owner, Direction coverFace, Direction inputSide) {
        if (inputSide != null && inputSide != coverFace || !active(owner, coverFace)) return null;
        return owner instanceof BronzeFluidPipeBlockEntity pipe ? pipe.openDrainTarget(coverFace, inputSide)
            : owner instanceof CatalogTransportBlockEntity pipe ? pipe.openDrainTarget(coverFace, inputSide) : null;
    }
    static boolean takeBlockUpdate(BlockEntity owner) {
        return owner instanceof BronzeFluidPipeBlockEntity pipe ? pipe.takeDrainBlockUpdate()
            : owner instanceof CatalogTransportBlockEntity catalogPipe && catalogPipe.takeDrainBlockUpdate();
    }
    public static void blockUpdated(ServerLevel level, BlockEntity owner) {
        if (!current(level, owner)) return;
        if (owner instanceof BronzeFluidPipeBlockEntity pipe) pipe.requestDrainBlockUpdate();
        else if (owner instanceof CatalogTransportBlockEntity pipe) pipe.requestDrainBlockUpdate();
    }
}
