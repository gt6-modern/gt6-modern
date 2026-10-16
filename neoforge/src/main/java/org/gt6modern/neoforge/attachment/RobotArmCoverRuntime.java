// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.RobotArmCoverProfile;
import org.gt6modern.neoforge.machine.HopperItemTransfer;

/** Ten exact source registrations; one selected slot pair on the global pre-tick phase. */
public final class RobotArmCoverRuntime {
    private RobotArmCoverRuntime() { }
    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!(owner instanceof SideAttachmentHost host) || !RobotArmCoverHosts.supports(owner)
                || !ConveyorCoverHosts.current(level, owner) || host.attachments().hostState().stopped()) return;
        long tick = level.getServer().getTickCount();
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            // Placement eligibility is checked only when installing. Source CoverData ticks
            // retained live covers on their world side after host rotation as well.
            if (installed == null) continue;
            var profile = RobotArmCoverProfile.find(installed.id()).orElse(null);
            if (profile == null || !profile.due(tick)) continue;
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(installed.id());
            var config = new RobotArmCoverProfile.Configuration((short) behavior.slot(installed), behavior.outward(installed));
            // A historical pipe OUT/target record remains saved and recoverable, but cannot
            // grant unsupported active pipe export; a paid monkeywrench restores source IN.
            if (RobotArmCoverHosts.isItemPipe(owner) && (config.outward() || !config.selectsSource())) continue;
            var face = AttachmentDirections.direction(side);
            var target = owner.getBlockPos().relative(face);
            var chunk = ConveyorCoverHosts.loadedChunk(level, target);
            if (chunk == null) continue;
            var source = config.outward()
                ? RobotArmCoverHosts.local(owner, face, config.selectsSource(), true)
                : RobotArmCoverHosts.adjacent(level, target, face.getOpposite(), config.selectsSource(), true);
            if (source == null) continue;
            var destination = config.outward()
                ? RobotArmCoverHosts.adjacent(level, target, face.getOpposite(), !config.selectsSource(), false)
                : RobotArmCoverHosts.local(owner, face, !config.selectsSource(), false);
            if (destination == null && config.outward() && !chunk.getBlockState(target).hasBlockEntity()
                    && chunk.getBlockEntities().get(target) == null) {
                var world = ConveyorCoverRuntime.worldTarget(level, target);
                if (world != null) {
                    destination = new RobotArmCoverHosts.Endpoint(world, Set.of());
                    // ST.moveTo's non-inventory fallback ignores the target slot selection.
                    if (!config.selectsSource()) config = new RobotArmCoverProfile.Configuration((short) 0, true);
                }
            }
            if (RobotArmCoverHosts.ready(level, source) && RobotArmCoverHosts.ready(level, destination)
                    && RobotArmCoverHosts.disjoint(source, destination)) move(source.handler(), destination.handler(), config);
        }
    }

    static int move(IItemHandler source, IItemHandler destination, RobotArmCoverProfile.Configuration config) {
        int selected = config.rawSlot();
        if (config.selectsSource()) {
            return selected < source.getSlots() ? HopperItemTransfer.moveConveyor(source, selected, destination) : 0;
        }
        if (selected >= destination.getSlots()) return 0;
        IItemHandler target = new SelectedSlot(destination, selected);
        for (int slot = 0; slot < source.getSlots(); slot++) {
            int moved = HopperItemTransfer.moveConveyor(source, slot, target);
            if (moved > 0) return moved;
        }
        return 0;
    }
    private record SelectedSlot(IItemHandler delegate, int selected) implements IItemHandler {
        private void check(int slot) { if (slot != 0) throw new IndexOutOfBoundsException("selected slot view: " + slot); }
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { check(slot); return delegate.getStackInSlot(selected).copy(); }
        @Override public int getSlotLimit(int slot) { check(slot); return delegate.getSlotLimit(selected); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { check(slot); return delegate.isItemValid(selected, stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { check(slot); return delegate.insertItem(selected, stack, simulate); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { check(slot); return delegate.extractItem(selected, amount, simulate); }
    }
}
