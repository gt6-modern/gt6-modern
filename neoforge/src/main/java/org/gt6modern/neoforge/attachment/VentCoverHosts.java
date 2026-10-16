// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.VentCoverProfile;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Finite ticking, owned-fluid hosts. Does not discover or publish a capability. */
public final class VentCoverHosts {
    private VentCoverHosts() { }

    public static boolean supports(BlockEntity owner) {
        return owner instanceof BronzeFluidPipeBlockEntity
            || owner instanceof CatalogTransportBlockEntity pipe
                && pipe.definition().kind() == TransportKind.FLUID_PIPE
            || owner instanceof MachineBlockEntity machine && machine.supportsMachineControl();
    }

    public static boolean hasVent(SideAttachmentHost host) {
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed != null && VentCoverProfile.find(installed.id()).isPresent()) return true;
        }
        return false;
    }

    public static boolean current(ServerLevel level, BlockEntity owner) {
        return PumpCoverHosts.current(level, owner);
    }

    /**
     * Null means legacy ANY, using only these hosts' existing context-free views.
     * Each call revalidates ownership and delegates all admission/state/material rules.
     * In particular this never unwraps a catalog pipe's temperature/gas policy or a
     * machine's input adapter. The separate Bronze lane keeps its existing contract.
     */
    static int fill(BlockEntity owner, Direction face, FluidStack offered) {
        if (!supports(owner) || !(owner.getLevel() instanceof ServerLevel level)
                || !current(level, owner)) return 0;
        IFluidHandler target;
        if (owner instanceof BronzeFluidPipeBlockEntity pipe) target = pipe.fluidHandler(face);
        else if (owner instanceof CatalogTransportBlockEntity pipe) target = pipe.fluidHandler(face);
        else target = ((MachineBlockEntity) owner).fluidHandler(face);
        return target == null ? 0 : target.fill(offered, IFluidHandler.FluidAction.EXECUTE);
    }
}
