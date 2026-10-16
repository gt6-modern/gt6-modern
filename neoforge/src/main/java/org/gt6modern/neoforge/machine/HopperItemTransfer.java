// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.transport.TransactionalItemTransfer;

import java.util.Objects;

/**
 * Legacy single-slot hopper-style transfer helper.
 *
 * <p>The {@code minimum} argument is an <em>admission rule</em>, not a guarantee:
 * a destination slot qualifies only if it can accept at least {@code minimum}
 * items in simulation. The transfer is then delegated to
 * {@link TransactionalItemTransfer#move}, which may still deliver fewer items
 * than the minimum on short execution; the actual delivered count is returned
 * as-is and any remainder is rolled back by the existing helper. This keeps
 * item conservation intact with no new transaction framework.</p>
 *
 * <p>SPDX-License-Identifier: AGPL-3.0-or-later</p>
 */
public final class HopperItemTransfer {

    private HopperItemTransfer() {
    }

    /**
     * Moves at least {@code minimum} items (up to {@code maximum}) from
     * {@code sourceSlot} of {@code source} into the first destination slot that
     * can accept at least {@code minimum} items.
     *
     * @param source      source handler, must be non-null
     * @param sourceSlot  source slot index
     * @param destination destination handler, must be non-null
     * @param minimum     admission threshold; {@code <= 0} yields {@code 0}
     * @param maximum     per-attempt bound; must be {@code >= minimum}
     * @return actual delivered count (may be less than {@code minimum} on short
     *         execution), or {@code 0} if no slot qualified
     */
    public static int moveAtLeast(IItemHandler source, int sourceSlot,
                                  IItemHandler destination, int minimum, int maximum) {
        return moveAtLeast(source, sourceSlot, destination, minimum, maximum, Integer.MAX_VALUE);
    }

    /** Source ST.move defaults: one pair, at most 64 and a destination total of at most 64. */
    public static int moveConveyor(IItemHandler source, int sourceSlot, IItemHandler destination) {
        ItemStack available = source.extractItem(sourceSlot, 64, true);
        if (available.isEmpty()) return 0;
        return moveAtLeast(source, sourceSlot, destination, 1,
            Math.min(64, available.getMaxStackSize()), Math.min(64, available.getMaxStackSize()));
    }

    private static int moveAtLeast(IItemHandler source, int sourceSlot,
                                   IItemHandler destination, int minimum, int maximum,
                                   int destinationTotalLimit) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        if (minimum <= 0 || maximum < minimum) {
            return 0;
        }

        ItemStack available = source.extractItem(sourceSlot, maximum, true);
        if (available.getCount() < minimum) {
            return 0;
        }

        int destinationSlots = destination.getSlots();
        for (int slot = 0; slot < destinationSlots; slot++) {
            ItemStack remainder = new SingleSlot(destination, slot, destinationTotalLimit).insertItem(0, available.copy(), true);
            int planned = available.getCount() - remainder.getCount();
            if (planned < minimum) {
                continue;
            }
            return TransactionalItemTransfer.move(
                    source, sourceSlot,
                    new SingleSlot(destination, slot, destinationTotalLimit),
                    Math.min(maximum, planned));
        }
        return 0;
    }

    /**
     * Exposes exactly one slot of a delegate handler, remapping local index
     * {@code 0} to {@code target}. Only consumed by the transfer helper.
     */
    private static record SingleSlot(IItemHandler delegate, int target, int destinationTotalLimit) implements IItemHandler {

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            check(slot);
            return delegate.getStackInSlot(target).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            check(slot);
            int room = Math.min(destinationTotalLimit, delegate.getSlotLimit(target))
                - delegate.getStackInSlot(target).getCount();
            if (room <= 0) {
                return stack.copy();
            }
            ItemStack offered = stack.getCount() <= room ? stack.copy() : stack.copyWithCount(room);
            ItemStack rejected = delegate.insertItem(target, offered, simulate);
            int accepted = offered.getCount() - rejected.getCount();
            if (accepted <= 0) {
                return stack.copy();
            }
            return stack.getCount() == accepted ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            check(slot);
            return delegate.extractItem(target, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            check(slot);
            return Math.min(delegate.getSlotLimit(target), destinationTotalLimit);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            check(slot);
            return delegate.isItemValid(target, stack);
        }

        private static void check(int slot) {
            if (slot != 0) {
                throw new IndexOutOfBoundsException("slot " + slot + " out of range for single-slot wrapper");
            }
        }
    }

public static int exportTo(CatalogHopperRuntime runtime, IItemHandler destination) {
    return exportTo(runtime, destination, stack -> true);
}

public static int exportTo(CatalogHopperRuntime runtime, IItemHandler destination, java.util.function.Predicate<net.minecraft.world.item.ItemStack> allowed) {
    java.util.Objects.requireNonNull(runtime, "runtime");
    if (destination == null) {
        return 0;
    }
    var policy = runtime.policy();
    IItemHandler internal = runtime.internalItemHandler();
    int moved = 0;
    while (policy.maximumBatch(moved) > 0) {
        int one = 0;
        if (policy.queue()) {
            int lastSlot = runtime.getContainerSize() - 1;
            if (allowed.test(internal.getStackInSlot(lastSlot))) {
                one = moveAtLeast(internal, lastSlot, destination, policy.minimumBatch(), policy.maximumBatch(moved), policy.mode());
            }
        } else {
            int size = runtime.getContainerSize();
            for (int slot = 0; slot < size; slot++) {
                if (!allowed.test(internal.getStackInSlot(slot))) {
                    continue;
                }
                one = moveAtLeast(internal, slot, destination, policy.minimumBatch(), policy.maximumBatch(moved));
                if (one > 0) {
                    break;
                }
            }
        }
        if (one <= 0) {
            break;
        }
        moved += one;
        if (policy.stopAfterFirstTransfer()) {
            break;
        }
    }
    return moved;
}

public static int pullFrom(IItemHandler source, IItemHandler destination) {
    if (source == null || destination == null) {
        return 0;
    }
    int slots = source.getSlots();
    for (int slot = 0; slot < slots; slot++) {
        int one = moveAtLeast(source, slot, destination, 1, 64);
        if (one > 0) {
            return one;
        }
    }
    return 0;
}
}
