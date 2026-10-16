// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogItemPipeRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Finite owned-inventory boundary for the ten Conveyors; never follows relay getters. */
public final class ConveyorCoverHosts {
    private ConveyorCoverHosts() { }

    public static boolean isItemPipe(BlockEntity entity) {
        return entity instanceof BrassItemPipeBlockEntity
            || entity instanceof CatalogTransportBlockEntity pipe
                && pipe.definition().kind() == TransportKind.ITEM_PIPE;
    }

    public static boolean supports(BlockEntity entity) {
        return isItemPipe(entity) || entity instanceof BatteryBoxBlockEntity
            || entity instanceof MachineBlockEntity machine && (localStorage(machine)
                || machine.mechanicalSafe() != null || machine.keyLockedSafe() != null);
    }

    private static boolean localStorage(MachineBlockEntity machine) {
        return machine.bookshelf() != null || machine.drawer() != null || machine.locker() != null
            || machine.hopper() != null || machine.massStorage() != null;
    }

    /** The enclosing control refresh must not load the Conveyor's absent neighbor first. */
    public static net.minecraft.world.level.SignalGetter signalView(net.minecraft.world.level.Level level,
            SideAttachmentHost host) {
        boolean robotArm = false;
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed != null && (org.gt6modern.core.attachment.RobotArmCoverProfile.find(installed.id()).isPresent()
                    || org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(installed.id()))) {
                robotArm = true; break;
            }
        }
        return hasConveyor(host) || robotArm ? CatalogTransportBlockEntity.loadedSignalView(level) : level;
    }

    public static boolean hasConveyor(SideAttachmentHost host) {
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed != null && org.gt6modern.core.attachment.ConveyorCoverProfile.find(installed.id()).isPresent()) return true;
        }
        return false;
    }

    public static LevelChunk loadedChunk(ServerLevel level, BlockPos position) {
        return level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
    }

    public static boolean current(ServerLevel level, BlockEntity owner) {
        if (owner == null || owner.isRemoved() || owner.getLevel() != level) return false;
        LevelChunk chunk = loadedChunk(level, owner.getBlockPos());
        return chunk != null && chunk.getBlockEntities().get(owner.getBlockPos()) == owner;
    }

    public static IItemHandler destination(BlockEntity entity, Direction face) {
        if (entity instanceof MachineBlockEntity machine && localStorage(machine)) return machine.itemHandler(face);
        if (entity instanceof BatteryBoxBlockEntity battery) return battery.itemHandler(face);
        if (entity instanceof BrassItemPipeBlockEntity pipe) return pipe.itemHandler(face);
        if (entity instanceof CatalogTransportBlockEntity pipe && isItemPipe(pipe)) return pipe.itemHandler(face);
        return null; // Safe exposes no automation, even when unlocked.
    }

    public static IItemHandler source(BlockEntity entity, Direction face) {
        if (entity instanceof MachineBlockEntity machine && localStorage(machine)) return machine.conveyorSource(face);
        if (entity instanceof BatteryBoxBlockEntity battery) return battery.conveyorSource(face);
        if (entity instanceof BrassItemPipeBlockEntity pipe) return pipe.conveyorSource(face);
        if (entity instanceof CatalogTransportBlockEntity pipe && isItemPipe(pipe)) return pipe.conveyorSource(face);
        return null;
    }

    /** Only native local inventories and these vanilla containers have a verified restore path. */
    public static IItemHandler adjacent(ServerLevel level, BlockPos pos, Direction face, boolean extracting) {
        LevelChunk chunk = loadedChunk(level, pos);
        if (chunk == null) return null;
        BlockEntity entity = chunk.getBlockEntities().get(pos);
        if (entity == null || !current(level, entity)) return null;
        if (supports(entity)) return extracting ? source(entity, face) : destination(entity, face);
        if (!(entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity
                || entity instanceof HopperBlockEntity || entity instanceof AbstractFurnaceBlockEntity)) return null;
        IItemHandler sided = CatalogItemPipeRuntime.loadedItemEndpoint(level, pos, face);
        if (sided == null || !extracting) return sided;
        if (entity instanceof WorldlyContainer container) {
            int[] slots = container.getSlotsForFace(face);
            return ownedSource(sided, (slot, stack) -> restoreContainer(container, slots[slot], stack));
        }
        // Chest endpoint already combines only loaded halves. InvWrapper permits the exact return.
        return ownedSource(sided, (slot, stack) -> sided.insertItem(slot, stack, false));
    }

    private static ItemStack restoreContainer(Container owner, int slot, ItemStack stack) {
        ItemStack present = owner.getItem(slot);
        if (!present.isEmpty() && !ItemStack.isSameItemSameComponents(present, stack)) return stack.copy();
        int limit = Math.min(owner.getMaxStackSize(), stack.getMaxStackSize());
        if (present.getCount() + stack.getCount() > limit) return stack.copy();
        owner.setItem(slot, stack.copyWithCount(present.getCount() + stack.getCount()));
        owner.setChanged();
        return ItemStack.EMPTY;
    }

    /**
     * Ephemeral view for one synchronous move. Extraction always uses the real face policy;
     * insertion can ONLY restore the same slot/components just extracted by this view.
     * The private backing callback never becomes a public reverse automation capability.
     * Targets that commit and then throw, or lie about acceptance, are outside this contract.
     */
    public static IItemHandler ownedSource(IItemHandler sided,
            BiFunction<Integer, ItemStack, ItemStack> restore) {
        if (sided == null) return null;
        return new IItemHandler() {
            private int extractedSlot = -1;
            private ItemStack outstanding = ItemStack.EMPTY;
            @Override public int getSlots() { return sided.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return sided.getStackInSlot(slot).copy(); }
            @Override public int getSlotLimit(int slot) { return sided.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                ItemStack result = sided.extractItem(slot, amount, simulate);
                if (!simulate) { extractedSlot = slot; outstanding = result.copy(); }
                return result;
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty()) return ItemStack.EMPTY;
                if (slot != extractedSlot || outstanding.isEmpty()
                    || !ItemStack.isSameItemSameComponents(outstanding, stack)
                    || stack.getCount() > outstanding.getCount()) return stack.copy();
                if (simulate) return ItemStack.EMPTY;
                ItemStack remainder = restore.apply(slot, stack.copy());
                outstanding.shrink(stack.getCount() - remainder.getCount());
                return remainder;
            }
        };
    }
}
