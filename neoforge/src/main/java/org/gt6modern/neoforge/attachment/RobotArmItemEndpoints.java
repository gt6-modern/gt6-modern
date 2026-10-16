// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Operation-local adapters. Designated indices are raw slots, never sided view indices. */
final class RobotArmItemEndpoints {
    private RobotArmItemEndpoints() { }

    static IItemHandler local(BlockEntity owner, Direction physicalFace, boolean designated, boolean extracting) {
        if (!RobotArmCoverHosts.supports(owner) || physicalFace == null) return null;
        if (!designated) return extracting ? ConveyorCoverHosts.source(owner, physicalFace)
            : ConveyorCoverHosts.destination(owner, physicalFace);
        IItemHandler raw = raw(owner);
        if (raw == null) return null;
        if (owner instanceof MachineBlockEntity machine && machine.drawer() != null) {
            // Drawer canInsert/ExtractItem2 accept every raw slot. Its accessible arrays only
            // govern the OTHER endpoint's traversal, not this selected-slot permission check.
            IItemHandler gated = new IItemHandler() {
                @Override public int getSlots() { return raw.getSlots(); }
                @Override public ItemStack getStackInSlot(int slot) { return raw.getStackInSlot(slot).copy(); }
                @Override public int getSlotLimit(int slot) { return raw.getSlotLimit(slot); }
                private boolean allowed(ItemStack stack, boolean insert) {
                    for (Direction face : Direction.values()) {
                        var side = AttachmentDirections.attachmentSide(face);
                        if (insert ? machine.attachments().allowsItemInsert(side, stack)
                                : machine.attachments().allowsItemExtract(side, stack)) return true;
                    }
                    return false;
                }
                @Override public boolean isItemValid(int slot, ItemStack stack) {
                    return allowed(stack, true) && raw.isItemValid(slot, stack);
                }
                @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    return allowed(stack, true) ? raw.insertItem(slot, stack.copy(), simulate) : stack.copy();
                }
                @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                    return allowed(raw.getStackInSlot(slot), false) ? raw.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
                }
            };
            return extracting ? ConveyorCoverHosts.ownedSource(gated,
                (slot, stack) -> raw.insertItem(slot, stack, false)) : gated;
        }
        return anyFace(raw, physicalFace, face -> extracting ? ConveyorCoverHosts.source(owner, face)
            : ConveyorCoverHosts.destination(owner, face), slot -> {
                if (owner instanceof MachineBlockEntity machine && machine.hopper() != null && machine.hopper().policy().queue()) {
                    if (slot == 0) return 0;
                    return slot == machine.hopper().getContainerSize() - 1 ? 1 : -1;
                }
                return slot;
            }, extracting);
    }

    private static IItemHandler raw(BlockEntity owner) {
        if (owner instanceof MachineBlockEntity machine) {
            if (machine.hopper() != null) return machine.hopper().internalItemHandler();
            return machine.itemHandler(null);
        }
        if (owner instanceof BatteryBoxBlockEntity battery) return battery.itemHandler(null);
        if (owner instanceof BrassItemPipeBlockEntity pipe) return pipe.itemHandler(null);
        if (owner instanceof CatalogTransportBlockEntity pipe) return pipe.itemHandler(null);
        return null;
    }

    /** Source permissions are any-face, with no simulated writes and no exported raw insertion. */
    private static IItemHandler anyFace(IItemHandler raw, Direction physicalFace,
            Function<Direction, IItemHandler> views, java.util.function.IntUnaryOperator mappedSlot,
            boolean extracting) {
        return new IItemHandler() {
            private IItemHandler extractionView;
            private int extractionSlot = -1;
            private int extractionRawSlot = -1;
            private ItemStack outstanding = ItemStack.EMPTY;
            @Override public int getSlots() { return raw.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return raw.getStackInSlot(slot).copy(); }
            @Override public int getSlotLimit(int slot) { return raw.getSlotLimit(slot); }
            private int mapped(int slot) { return slot >= 0 && slot < getSlots() ? mappedSlot.applyAsInt(slot) : -1; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return !extracting && insertItem(slot, stack, true).getCount() < stack.getCount();
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty()) return ItemStack.EMPTY;
                if (extracting) {
                    if (extractionView == null || extractionRawSlot != slot || outstanding.isEmpty()
                            || !ItemStack.isSameItemSameComponents(outstanding, stack)
                            || stack.getCount() > outstanding.getCount()) return stack.copy();
                    if (simulate) return ItemStack.EMPTY;
                    var remainder = extractionView.insertItem(extractionSlot, stack.copy(), false);
                    outstanding.shrink(stack.getCount() - remainder.getCount());
                    return remainder;
                }
                int mapped = mapped(slot);
                if (mapped < 0) return stack.copy();
                // ST.canPut first authorizes ANY face, then invokes the physical fallback.
                // Known local predicates are pure except pipe input-origin recording. Prefer
                // the physical view only when it accepts; otherwise retain the first accepting
                // face. This preserves an empty pipe's fallback origin without mutating on simulate.
                IItemHandler chosen = accepting(physicalFace, mapped, stack);
                if (chosen == null) for (Direction face : Direction.values()) {
                    chosen = accepting(face, mapped, stack);
                    if (chosen != null) break;
                }
                return chosen == null ? stack.copy() : chosen.insertItem(mapped, stack.copy(), simulate);
            }
            private IItemHandler accepting(Direction face, int slot, ItemStack stack) {
                IItemHandler view = views.apply(face);
                return view != null && slot < view.getSlots()
                    && view.insertItem(slot, stack.copy(), true).getCount() < stack.getCount() ? view : null;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                int mapped = mapped(slot);
                if (!extracting || mapped < 0 || amount <= 0) return ItemStack.EMPTY;
                for (Direction face : Direction.values()) {
                    IItemHandler view = views.apply(face);
                    if (view == null || mapped >= view.getSlots()) continue;
                    ItemStack available = view.extractItem(mapped, amount, true);
                    if (available.isEmpty()) continue;
                    if (simulate) return available.copy();
                    ItemStack result = view.extractItem(mapped, amount, false);
                    extractionView = view; extractionSlot = mapped; extractionRawSlot = slot; outstanding = result.copy();
                    return result;
                }
                return ItemStack.EMPTY;
            }
        };
    }

    static IItemHandler vanilla(Container container, Direction physicalFace, boolean designated, boolean extracting) {
        IItemHandler view;
        if (!designated) {
            view = container instanceof WorldlyContainer sided ? new SidedInvWrapper(sided, physicalFace) : new InvWrapper(container);
            IItemHandler actual = view;
            return extracting ? ConveyorCoverHosts.ownedSource(actual, (slot, stack) -> restore(container,
                container instanceof WorldlyContainer sided ? sided.getSlotsForFace(physicalFace)[slot] : slot, stack)) : actual;
        }
        IItemHandler raw = new InvWrapper(container);
        view = new IItemHandler() {
            @Override public int getSlots() { return container.getContainerSize(); }
            @Override public ItemStack getStackInSlot(int slot) { return container.getItem(slot).copy(); }
            @Override public int getSlotLimit(int slot) { return container.getMaxStackSize(); }
            private boolean allowed(int slot, ItemStack stack, boolean insert) {
                if (slot < 0 || slot >= getSlots() || insert && !container.canPlaceItem(slot, stack)) return false;
                if (!(container instanceof WorldlyContainer sided)) return true;
                for (Direction face : Direction.values()) {
                    if (insert ? sided.canPlaceItemThroughFace(slot, stack, face)
                            : sided.canTakeItemThroughFace(slot, stack, face)) return true;
                }
                return false;
            }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return allowed(slot, stack, true); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return allowed(slot, stack, true) ? raw.insertItem(slot, stack.copy(), simulate) : stack.copy();
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot < 0 || slot >= getSlots()) return ItemStack.EMPTY;
                return allowed(slot, container.getItem(slot), false) ? raw.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
        };
        return extracting ? ConveyorCoverHosts.ownedSource(view, (slot, stack) -> restore(container, slot, stack)) : view;
    }

    private static ItemStack restore(Container owner, int slot, ItemStack stack) {
        ItemStack present = owner.getItem(slot);
        if (!present.isEmpty() && !ItemStack.isSameItemSameComponents(present, stack)) return stack.copy();
        if (present.getCount() + stack.getCount() > Math.min(owner.getMaxStackSize(), stack.getMaxStackSize())) return stack.copy();
        owner.setItem(slot, stack.copyWithCount(present.getCount() + stack.getCount()));
        owner.setChanged();
        return ItemStack.EMPTY;
    }
}
