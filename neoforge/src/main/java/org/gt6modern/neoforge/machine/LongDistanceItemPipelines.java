// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/** Insertion-only inventory proxy; the endpoint owns no items and performs no autonomous transfer. */
public final class LongDistanceItemPipelines {
    private LongDistanceItemPipelines() {}

    public record PipelineInfo(Optional<BlockPos> sender, boolean hasLoadedTarget,
                               Optional<BlockPos> targetHint) {}

    public static void rescan(LongDistanceItemPipelineBlockEntity source) {
        LongDistancePipelines.rescan(source);
    }

    public static PipelineInfo inspect(LongDistanceItemPipelineBlockEntity source) {
        var info = LongDistancePipelines.inspect(source);
        return new PipelineInfo(info.sender(), info.hasLoadedTarget(), info.targetHint());
    }

    static int slots(LongDistanceItemPipelineBlockEntity source) {
        return query(source, 0, IItemHandler::getSlots);
    }

    static ItemStack stackInSlot(LongDistanceItemPipelineBlockEntity source, int slot) {
        return query(source, ItemStack.EMPTY, destination -> stackInSlot(destination, slot));
    }

    static int slotLimit(LongDistanceItemPipelineBlockEntity source, int slot) {
        return query(source, 0, destination -> slotLimit(destination, slot));
    }

    static boolean valid(LongDistanceItemPipelineBlockEntity source, int slot, ItemStack stack) {
        return query(source, false, destination -> valid(destination, slot, stack));
    }

    static ItemStack insert(LongDistanceItemPipelineBlockEntity source, int slot, ItemStack offered, boolean simulate) {
        if (offered.isEmpty()) return ItemStack.EMPTY;
        return query(source, offered.copy(), destination -> insert(destination, slot, offered, simulate));
    }

    static ItemStack stackInSlot(IItemHandler destination, int slot) {
        return hasSlot(destination, slot) ? destination.getStackInSlot(slot).copy() : ItemStack.EMPTY;
    }

    static int slotLimit(IItemHandler destination, int slot) {
        return hasSlot(destination, slot) ? destination.getSlotLimit(slot) : 0;
    }

    static boolean valid(IItemHandler destination, int slot, ItemStack stack) {
        return hasSlot(destination, slot) && destination.isItemValid(slot, stack.copy());
    }

    static ItemStack insert(IItemHandler destination, int slot, ItemStack offered, boolean simulate) {
        return hasSlot(destination, slot) ? destination.insertItem(slot, offered.copy(), simulate).copy() : offered.copy();
    }

    private static boolean hasSlot(IItemHandler destination, int slot) {
        return slot >= 0 && slot < destination.getSlots();
    }

    private static <T> T query(LongDistanceItemPipelineBlockEntity source, T missing, Function<IItemHandler, T> operation) {
        return LongDistancePipelines.query(source, null, missing, target -> {
            // Re-read the sided capability on every call. The receiver's own handler/cover is never queried.
            var destination = target.level().getCapability(Capabilities.ItemHandler.BLOCK,
                target.position(), target.side());
            return destination == null ? missing : operation.apply(destination);
        });
    }

    static void changed(Level world, BlockPos pos) { LongDistancePipelines.changed(world, pos); }
    static void endpointChanged(LongDistanceItemPipelineBlockEntity endpoint) {
        LongDistancePipelines.endpointChanged(endpoint);
    }
    static void removed(Level world, BlockPos pos) { LongDistancePipelines.removed(world, pos); }
}
