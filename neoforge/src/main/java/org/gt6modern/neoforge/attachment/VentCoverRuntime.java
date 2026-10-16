// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.VentCoverProfile;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** CoverVent pre-tick: environmental collection, no energy or stored source debit. */
public final class VentCoverRuntime {
    private VentCoverRuntime() { }

    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!(owner instanceof SideAttachmentHost host) || !VentCoverHosts.supports(owner)
                || !VentCoverHosts.current(level, owner) || host.attachments().hostState().stopped()) return;
        long tick = level.getServer().getTickCount();
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed == null || !host.canInstallAttachment(side)) continue;
            var profile = VentCoverProfile.find(installed.id()).orElse(null);
            if (profile == null || !profile.due(tick, side.ordinal())) continue;
            ResourceLocation dimension = level.dimension().location();
            var air = profile.nativeAir(NamespacedId.parse(dimension.toString())).orElse(null);
            // Custom dimensions/biomes and Galacticraft are not inferred as Overworld air.
            if (air == null) continue;
            var face = AttachmentDirections.direction(side);
            if (!collectableAir(level, owner.getBlockPos().relative(face))) continue;
            var fluid = Gt6Fluids.source(FluidId.parse(air.toString())).get();
            profile.firstAcceptedFill(side.ordinal(), (attempt, amount) ->
                VentCoverHosts.fill(owner, attempt == VentCoverProfile.ANY_SIDE ? null : face,
                    new FluidStack(fluid, amount)));
        }
    }

    /** WD.collectable_air: non-colliding, non-liquid; flowers/fire are not excluded as non-air. */
    static boolean collectableAir(ServerLevel level, BlockPos position) {
        if (level.isOutsideBuildHeight(position) || PumpCoverHosts.loadedChunk(level, position) == null) return false;
        var view = CatalogTransportBlockEntity.loadedSignalView(level);
        var state = view.getBlockState(position);
        return state.getFluidState().isEmpty() && state.getCollisionShape(view, position).isEmpty();
    }
}
