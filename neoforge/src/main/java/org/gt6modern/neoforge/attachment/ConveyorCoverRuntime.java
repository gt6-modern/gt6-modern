// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.ConveyorCoverProfile;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.gt6modern.neoforge.machine.HopperItemTransfer;
import org.gt6modern.neoforge.machine.HopperWorldRuntime;

/** Legacy Conveyor pre-tick consumer, deliberately restricted to its ten identities. */
public final class ConveyorCoverRuntime {
    private ConveyorCoverRuntime() { }

    /** Called after cover control refresh and before the owning inventory's normal tick. */
    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!(owner instanceof SideAttachmentHost host) || !ConveyorCoverHosts.supports(owner)
                || !ConveyorCoverHosts.current(level, owner) || host.attachments().hostState().stopped()) return;
        long globalTick = level.getServer().getTickCount();
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed == null || !host.canInstallAttachment(side)) continue;
            var profile = ConveyorCoverProfile.find(installed.id()).orElse(null);
            if (profile == null || !profile.due(globalTick)) continue;
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(installed.id());
            boolean outward = behavior.outward(installed);
            Direction direction = AttachmentDirections.direction(side);
            BlockPos target = owner.getBlockPos().relative(direction);
            var chunk = ConveyorCoverHosts.loadedChunk(level, target);
            if (chunk == null) continue;
            IItemHandler source = outward ? ConveyorCoverHosts.source(owner, direction)
                : ConveyorCoverHosts.adjacent(level, target, direction.getOpposite(), true);
            if (source == null) continue;
            IItemHandler destination = outward
                ? ConveyorCoverHosts.adjacent(level, target, direction.getOpposite(), false)
                : ConveyorCoverHosts.destination(owner, direction);
            // A block entity/unknown capability is not an invitation to eject through it.
            if (destination == null && outward && !chunk.getBlockState(target).hasBlockEntity()) {
                destination = worldTarget(level, target);
            }
            if (destination != null) move(source, destination);
        }
    }

    static int move(IItemHandler source, IItemHandler destination) {
        for (int slot = 0; slot < source.getSlots(); slot++) {
            int moved = HopperItemTransfer.moveConveyor(source, slot, destination);
            if (moved > 0) return moved; // first source/destination pair, never fill the next slot
        }
        return 0;
    }

    static IItemHandler worldTarget(ServerLevel level, BlockPos position) {
        var chunk = ConveyorCoverHosts.loadedChunk(level, position);
        if (chunk == null) return null;
        var state = chunk.getBlockState(position);
        if (state.getBlock() instanceof BaseRailBlock) return null;
        boolean garbage = state.getBlock() instanceof BaseFireBlock
            || state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
            || state.isAir() && position.getY() <= level.getMinBuildHeight();
        if (!garbage) return new HopperWorldRuntime.EjectionTarget(level, position);
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && pool.depositAccepted(stack, stack.getCount(), true) > 0;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot != 0) return stack.copy();
                int accepted = pool.depositAccepted(stack, stack.getCount(), simulate);
                return accepted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
            }
        };
    }
}
