// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.PumpCoverProfile;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.gt6modern.neoforge.machine.FluidTapTransactionalSource;

/** CoverPump L67–74. Hook after cover-controller refresh and before the host's normal work. */
public final class PumpCoverRuntime {
    private PumpCoverRuntime() { }

    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!(owner instanceof SideAttachmentHost host) || !PumpCoverHosts.supports(owner)
                || !PumpCoverHosts.current(level, owner) || host.attachments().hostState().stopped()) return;
        long tick = level.getServer().getTickCount();
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed == null || !host.canInstallAttachment(side)) continue;
            var profile = PumpCoverProfile.find(installed.id()).orElse(null);
            if (profile == null || !profile.due(tick)) continue;
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(installed.id());
            // A historical OUT pipe save must never actively export before load normalization.
            boolean outward = !PumpCoverHosts.isFluidPipe(owner) && behavior.outward(installed);
            var face = AttachmentDirections.direction(side);
            var neighbor = PumpCoverHosts.adjacent(level, owner, face);
            if (neighbor == null) continue; // No world blocks, air, cauldrons or unowned relays.
            var target = outward ? PumpCoverHosts.destination(neighbor, face.getOpposite())
                : PumpCoverHosts.destination(owner, face);
            if (target == null) continue;
            try (var source = outward ? PumpCoverHosts.source(owner, face)
                    : PumpCoverHosts.source(neighbor, face.getOpposite())) {
                if (source != null) move(source, target, profile.throughput());
            }
        }
    }

    /** Natural untyped drain chooses the first fluid. First zero ends this face's budget. */
    static int move(FluidTapTransactionalSource source, IFluidHandler destination, int budget) {
        int moved = 0;
        while (moved < budget) {
            int delivered;
            try (var adapter = new ReturnView(source)) {
                delivered = TransactionalFluidTransfer.move(adapter, destination, budget - moved);
            }
            if (delivered <= 0) break;
            moved += delivered;
        }
        return moved;
    }

    /** One synchronous attempt's reverse fill is ONLY the outstanding same-component debit. */
    static final class ReturnView implements IFluidHandler, AutoCloseable {
        private final FluidTapTransactionalSource owned;
        private FluidStack outstanding = FluidStack.EMPTY;
        private boolean closed;
        ReturnView(FluidTapTransactionalSource owned) { this.owned = java.util.Objects.requireNonNull(owned); }
        private void check() { if (closed) throw new IllegalStateException("Closed Pump transfer view"); }
        @Override public int getTanks() { check(); return owned.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { check(); return owned.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { check(); return owned.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { check(); return false; }
        @Override public FluidStack drain(int amount, FluidAction action) {
            check();
            if (action.execute()) throw new IllegalStateException("Pump executes only identity-bound drain");
            return owned.drain(amount, action);
        }
        @Override public FluidStack drain(FluidStack request, FluidAction action) {
            check();
            if (action.execute() && !outstanding.isEmpty()) throw new IllegalStateException("Unsettled Pump debit");
            var result = owned.drain(request, action);
            if (action.execute()) {
                outstanding = result.copy();
                if (!result.isEmpty() && (result.getAmount() > request.getAmount()
                        || !FluidStack.isSameFluidSameComponents(result, request))) {
                    owned.restoreExactly(result);
                    outstanding = FluidStack.EMPTY;
                    throw new IllegalStateException("Owned Pump source changed its typed debit");
                }
            }
            return result;
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            check();
            if (stack.isEmpty() || outstanding.isEmpty() || stack.getAmount() > outstanding.getAmount()
                    || !FluidStack.isSameFluidSameComponents(stack, outstanding)) return 0;
            if (action.execute()) {
                owned.restoreExactly(stack);
                outstanding.shrink(stack.getAmount());
            }
            return stack.getAmount();
        }
        @Override public void close() { closed = true; outstanding = FluidStack.EMPTY; }
    }
}
