// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.PressureValveCoverProfile;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Finite single-channel ownership and presence-aware loaded neighbor lookup. */
public final class PressureValveCoverHosts {
    private PressureValveCoverHosts() { }
    public static boolean supports(BlockEntity owner) {
        return owner instanceof BronzeFluidPipeBlockEntity
            || owner instanceof CatalogTransportBlockEntity pipe
                && pipe.definition().kind() == TransportKind.FLUID_PIPE && pipe.definition().channelCount() == 1;
    }
    public static boolean unreadable(Object owner) {
        return owner instanceof BronzeFluidPipeBlockEntity bronze && bronze.hasUnreadablePressureValveState()
            || owner instanceof CatalogTransportBlockEntity pipe && pipe.hasUnreadablePressureValveState();
    }
    public static boolean hasValve(BlockEntity owner, Direction face) {
        return owner instanceof SideAttachmentHost host && face != null
            && host.attachments().attachment(AttachmentDirections.attachmentSide(face))
                .filter(a -> PressureValveCoverProfile.find(a.id()).isPresent()).isPresent();
    }
    public static boolean adjacentPipe(ServerLevel level, BlockEntity owner, Direction face) {
        var chunk = PumpCoverHosts.loadedChunk(level, owner.getBlockPos().relative(face));
        return chunk != null && PumpCoverHosts.isFluidPipe(chunk.getBlockEntities().get(owner.getBlockPos().relative(face)));
    }
    public static boolean canInstall(ServerLevel level, BlockEntity owner, Direction face) {
        return supports(owner) && !unreadable(owner) && PumpCoverHosts.current(level, owner)
            && PumpCoverHosts.loadedChunk(level, owner.getBlockPos().relative(face)) != null
            && !adjacentPipe(level, owner, face);
    }
    public static long age(BlockEntity owner) {
        return owner instanceof BronzeFluidPipeBlockEntity bronze ? bronze.observedServerTicks()
            : owner instanceof CatalogTransportBlockEntity pipe ? pipe.observedServerTicks() : 0;
    }
    public static boolean disconnected(BlockEntity owner, Direction face) {
        return owner instanceof BronzeFluidPipeBlockEntity bronze ? bronze.pressureValveDisconnected(face)
            : owner instanceof CatalogTransportBlockEntity pipe && pipe.pressureValveDisconnected(face);
    }
    public static boolean setDisconnected(BlockEntity owner, Direction face, boolean value) {
        return owner instanceof BronzeFluidPipeBlockEntity bronze ? bronze.setPressureValveDisconnected(face, value)
            : owner instanceof CatalogTransportBlockEntity pipe && pipe.setPressureValveDisconnected(face, value);
    }
    public static PressureValveOwnedSource source(BlockEntity owner, Direction face) {
        return owner instanceof BronzeFluidPipeBlockEntity bronze ? bronze.openPressureValveSource(face)
            : owner instanceof CatalogTransportBlockEntity pipe ? pipe.openPressureValveSource(face) : null;
    }
    public enum Presence { UNAVAILABLE, SUPPORTED_TANK, PRESENT_UNSUPPORTED, NO_TANK }
    public record Target(Presence presence, BlockEntity owner, IFluidHandler handler) { }
    static Target target(ServerLevel level, BlockEntity owner, Direction face) {
        var pos = owner.getBlockPos().relative(face);
        if (!PumpCoverHosts.current(level, owner) || level.isOutsideBuildHeight(pos)) return new Target(Presence.UNAVAILABLE, null, null);
        var chunk = PumpCoverHosts.loadedChunk(level, pos);
        if (chunk == null) return new Target(Presence.UNAVAILABLE, null, null);
        var neighbor = chunk.getBlockEntities().get(pos);
        if (neighbor != null) {
            if (!PumpCoverHosts.current(level, neighbor)) return new Target(Presence.UNAVAILABLE, neighbor, null);
            if (PumpCoverHosts.isFluidPipe(neighbor) || unreadable(neighbor)) return new Target(Presence.PRESENT_UNSUPPORTED, neighbor, null);
            IFluidHandler handler = PumpCoverHosts.destination(neighbor, face.getOpposite());
            if (handler != null) return new Target(Presence.SUPPORTED_TANK, neighbor, handler);
            // Unknown BE ownership is not absence, including rejected/relayed capabilities.
            return new Target(Presence.PRESENT_UNSUPPORTED, neighbor, null);
        }
        // A declared but not yet materialized BE is unavailable, not proven tank absence.
        // Do not ask a capability provider to create it as a side effect of this lookup.
        if (chunk.getBlockState(pos).hasBlockEntity()) return new Target(Presence.UNAVAILABLE, null, null);
        // A block-only capability still represents a tank, never permission to exhaust.
        if (level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face.getOpposite()) != null)
            return new Target(Presence.PRESENT_UNSUPPORTED, null, null);
        return new Target(Presence.NO_TANK, null, null);
    }
}
