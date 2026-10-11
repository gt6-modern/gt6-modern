// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.PolicyGatedFluidHandler;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;

/** Self-delegating, one-hop source Filter. Configuration samples are never transported inventory. */
public final class FilterRuntime {
    private final MachineBlockEntity host;
    private final FilterProfile profile;
    private final FilterState state;
    private final BooleanSupplier available;
    private final IItemHandler[] items = new IItemHandler[7];
    private final IFluidHandler[] fluids = new IFluidHandler[7];
    private List<ItemStack> samples = new ArrayList<>(Collections.nCopies(FilterState.SLOT_COUNT, ItemStack.EMPTY));
    private Direction front;
    private Direction second;

    public FilterRuntime(MachineBlockEntity host, MachineCatalogEntry entry, BooleanSupplier available) {
        this.host = Objects.requireNonNull(host);
        this.profile = Objects.requireNonNull(FilterProfile.of(entry), "Not a Filter profile");
        this.available = Objects.requireNonNull(available);
        this.state = new FilterState(profile);
        this.front = host.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
                ? host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        this.second = front.getOpposite();
        for (int i = 0; i < 7; i++) {
            Direction side = i == 6 ? null : Direction.values()[i];
            if (profile.inventory()) {
                IItemHandler raw = new ItemView(side);
                items[i] = side == null ? raw : new PolicyGatedItemHandler(raw, host.attachments(),
                        AttachmentDirections.attachmentSide(side));
            }
            if (profile.fluid()) {
                IFluidHandler raw = new FluidView(side);
                fluids[i] = side == null ? raw : new PolicyGatedFluidHandler(raw, host.attachments(),
                        AttachmentDirections.attachmentSide(side));
            }
        }
    }

    public static boolean supports(MachineCatalogEntry entry) { return FilterProfile.of(entry) != null; }
    public MachineBlockEntity host() { return host; }
    public FilterProfile profile() { return profile; }
    public FilterState state() { return state; }
    public Direction front() { return front; }
    public Direction second() { return second; }
    public int slotCount() { return profile.prefix() ? 1 : FilterState.SLOT_COUNT; }
    public boolean canUse(Player player) { return host.canUseStorage(player); }
    public IItemHandler items(Direction access) { return items[index(access)]; }
    public IFluidHandler fluids(Direction access) { return fluids[index(access)]; }
    private static int index(Direction side) { return side == null ? 6 : side.ordinal(); }
    ItemStack sample(int slot) { return samples.get(slot).copy(); }

    /** Authoritative configuration setter used by a validated menu held-item click. */
    public boolean setItemRule(int slot, ItemStack held) {
        if (!mayMutate() || held.isEmpty() || slot < 0 || slot >= slotCount()) return false;
        if (profile.prefix()) return selectPrefix(held);
        if (!profile.inventory()) {
            return setFluidRule(slot, FilterPrefixResolver.fluidSample(held.copyWithCount(1), true, false));
        }
        var identity = FilterItemIdentities.of(held, registries());
        if (identity.isEmpty()) return false;
        boolean changed = state.setRule(slot, FilterState.Rule.item(identity.orElseThrow()));
        changed |= !ItemStack.isSameItemSameComponents(samples.get(slot), held);
        // Keep an exact count-one source sample, not the display-only copy or a relaxed clone.
        samples.set(slot, held.copyWithCount(1));
        if (changed) changed();
        return changed;
    }

    public boolean setFluidRule(int slot, FluidStack fluid) {
        if (!mayMutate() || !profile.fluid() || profile.prefix() || fluid.isEmpty()
                || slot < 0 || slot >= FilterState.SLOT_COUNT) return false;
        String id = BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
        boolean changed = state.setRule(slot, FilterState.Rule.fluid(id));
        samples.set(slot, ItemStack.EMPTY);
        if (changed) changed();
        return changed;
    }

    public boolean clearRule(int slot) {
        if (!mayMutate() || slot < 0 || slot >= slotCount()) return false;
        if (profile.prefix()) {
            boolean changed = state.setPrefix("");
            if (changed) changed();
            return changed;
        }
        boolean changed = state.setRule(slot, FilterState.Rule.empty());
        samples.set(slot, ItemStack.EMPTY);
        if (changed) changed();
        return changed;
    }

    public boolean relaxRule(int slot) {
        if (!mayMutate() || profile.prefix() || slot < 0 || slot >= slotCount()) return false;
        FilterState.Rule rule = state.rule(slot);
        if (rule.identity() == null) return false;
        if (profile.fluid()) {
            FluidStack fluid = FilterPrefixResolver.fluidSample(sample(slot), true, true);
            if (!fluid.isEmpty()) return setFluidRule(slot, fluid);
        }
        boolean changed = state.setRule(slot, rule.relaxed());
        if (changed) changed();
        return changed;
    }

    public boolean shiftCopy(ItemStack sample) {
        if (!mayMutate() || profile.prefix() || sample.isEmpty()) return false;
        int slot = state.firstEmpty();
        if (slot < 0) return false;
        if (profile.inventory()) {
            var identity = FilterItemIdentities.of(sample, registries());
            if (identity.isEmpty() || state.matchesAny(identity.orElseThrow())) return false;
            return setItemRule(slot, sample);
        }
        FluidStack fluid = FilterPrefixResolver.fluidSample(sample.copyWithCount(1), false, false);
        if (fluid.isEmpty() || state.matchesFluid(BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString())) return false;
        return setFluidRule(slot, fluid);
    }

    public boolean selectPrefix(ItemStack sample) {
        if (!mayMutate() || !profile.prefix()) return false;
        String next = FilterPrefixResolver.select(state.prefix(), sample.copyWithCount(1));
        boolean changed = state.setPrefix(next);
        if (changed) changed();
        return changed;
    }

    public boolean toggleInverted() {
        if (!mayMutate()) return false;
        state.toggleInverted();
        changed();
        return true;
    }

    public boolean clear() {
        if (!mayMutate()) return false;
        boolean changed = state.clear();
        samples = new ArrayList<>(Collections.nCopies(FilterState.SLOT_COUNT, ItemStack.EMPTY));
        if (changed) changed();
        return changed;
    }

    public boolean setFront(Direction facing) {
        Objects.requireNonNull(facing);
        if (!mayMutate() || front == facing) return false;
        front = facing;
        changed();
        return true;
    }

    public boolean setSecond(Direction facing) {
        Objects.requireNonNull(facing);
        if (!mayMutate() || second == facing) return false;
        second = facing;
        changed();
        return true;
    }

    /** Pinned inverse placement: yaw direction, with the source's exact ±65 degree thresholds. */
    public void initializePlacement(LivingEntity placer) {
        if (!mayMutate() || placer == null) return;
        front = placer.getXRot() >= 65 ? Direction.DOWN
                : placer.getXRot() <= -65 ? Direction.UP : placer.getDirection();
        second = front.getOpposite();
        changed();
    }

    public CompoundTag save(HolderLookup.Provider registries) { return FilterStateCodec.save(this, registries, true); }
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        apply(FilterStateCodec.load(tag, profile, registries, front, second, true));
    }
    public void loadConfiguration(CompoundTag tag, HolderLookup.Provider registries) {
        apply(FilterStateCodec.load(tag, profile, registries, front, second, false));
        changed();
    }
    private void apply(FilterStateCodec.Snapshot snapshot) {
        state.replace(snapshot.inverted(), snapshot.prefix(), snapshot.rules());
        samples = new ArrayList<>(snapshot.samples().stream().map(ItemStack::copy).toList());
        front = snapshot.front();
        second = snapshot.second();
    }

    /** Immutable UI copies use existing item carriers only; no display item is registered or obtainable. */
    public ItemStack displayStack(int slot) {
        if (slot < 0 || slot >= slotCount()) return ItemStack.EMPTY;
        CompoundTag marker = new CompoundTag();
        ItemStack result;
        if (profile.prefix()) {
            if (state.prefix().isEmpty()) return ItemStack.EMPTY;
            result = FilterPrefixResolver.representative(state.prefix(), host.getLevel() == null ? 0 : host.getLevel().getGameTime());
            if (result.isEmpty()) return ItemStack.EMPTY;
            marker.putString("mode", "PREFIX");
            marker.putString("prefix", state.prefix());
        } else {
            FilterState.Rule rule = state.rule(slot);
            if (rule.mode() == FilterState.Mode.EMPTY) return ItemStack.EMPTY;
            marker.putString("mode", rule.mode().name());
            if (rule.mode() == FilterState.Mode.FLUID) {
                var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(rule.fluidId()));
                result = new ItemStack(fluid.getBucket() == Items.AIR ? Items.BUCKET : fluid.getBucket());
                marker.putString("fluid", rule.fluidId());
            } else result = sample(slot);
        }
        result = result.copyWithCount(1);
        CompoundTag custom = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        custom.put(FilterMenu.DISPLAY_TAG, marker);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        return result;
    }

    /** Local source hint only; this does not implement or schedule a LogisticsCore. */
    public List<FilterState.Rule> logisticsRules() { return state.inverted() || profile.prefix() ? null : state.rules(); }
    public String logisticsPrefix() { return !profile.prefix() || state.inverted() || state.prefix().isEmpty() ? null : state.prefix(); }

    private HolderLookup.Provider registries() {
        return host.getLevel() == null ? net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
                : host.getLevel().registryAccess();
    }
    private boolean mayMutate() { return host.getLevel() == null || !host.getLevel().isClientSide; }
    private void changed() {
        host.setChanged();
        if (host.getLevel() instanceof ServerLevel level) {
            level.invalidateCapabilities(host.getBlockPos());
            level.sendBlockUpdated(host.getBlockPos(), host.getBlockState(), host.getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(host.getBlockPos(), host.getBlockState().getBlock());
        }
    }
    private IItemHandler itemEndpoint(Direction access) {
        return available.getAsBoolean() ? ExtenderTargetResolver.items(host, front, second, access) : null;
    }
    private IFluidHandler fluidEndpoint(Direction access) {
        return available.getAsBoolean() ? ExtenderTargetResolver.fluids(host, front, second, access) : null;
    }
    private boolean allows(Direction access, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (access == front) return true;
        var identity = FilterItemIdentities.of(stack, registries());
        return identity.isPresent() && state.allowsItem(identity.orElseThrow(),
                profile.prefix() ? FilterPrefixResolver.memberships(stack) : List.of());
    }
    private boolean allows(Direction access, FluidStack stack) {
        return !stack.isEmpty() && (access == front
                || state.allowsFluid(BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString()));
    }

    private final class ItemView implements IItemHandler {
        private final Direction side;
        private ItemView(Direction side) { this.side = side; }
        @Override public int getSlots() { IItemHandler target = itemEndpoint(side); return target == null ? 0 : target.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) {
            IItemHandler target = itemEndpoint(side);
            return valid(target, slot) ? target.getStackInSlot(slot).copy() : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) {
            IItemHandler target = itemEndpoint(side);
            return valid(target, slot) ? target.getSlotLimit(slot) : 0;
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler target = itemEndpoint(side);
            return valid(target, slot) && allows(side, stack) && target.isItemValid(slot, stack);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler target = itemEndpoint(side);
            return valid(target, slot) && allows(side, stack) ? target.insertItem(slot, stack.copy(), simulate) : stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler target = itemEndpoint(side);
            if (!valid(target, slot) || amount <= 0) return ItemStack.EMPTY;
            ItemStack candidate = target.extractItem(slot, amount, true);
            if (!allows(side, candidate)) return ItemStack.EMPTY;
            return simulate ? candidate.copy() : target.extractItem(slot, candidate.getCount(), false);
        }
        private boolean valid(IItemHandler target, int slot) { return target != null && slot >= 0 && slot < target.getSlots(); }
    }

    private final class FluidView implements IFluidHandler {
        private final Direction side;
        private FluidView(Direction side) { this.side = side; }
        @Override public int getTanks() { IFluidHandler target = fluidEndpoint(side); return target == null ? 0 : target.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) {
            IFluidHandler target = fluidEndpoint(side);
            return valid(target, tank) ? target.getFluidInTank(tank).copy() : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int tank) {
            IFluidHandler target = fluidEndpoint(side);
            return valid(target, tank) ? target.getTankCapacity(tank) : 0;
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            IFluidHandler target = fluidEndpoint(side);
            return valid(target, tank) && allows(side, stack) && target.isFluidValid(tank, stack);
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            IFluidHandler target = fluidEndpoint(side);
            return target != null && allows(side, stack) ? target.fill(stack, action) : 0;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            IFluidHandler target = fluidEndpoint(side);
            return target != null && allows(side, stack) ? target.drain(stack, action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            IFluidHandler target = fluidEndpoint(side);
            if (target == null || amount <= 0) return FluidStack.EMPTY;
            FluidStack candidate = target.drain(amount, FluidAction.SIMULATE);
            if (!allows(side, candidate)) return FluidStack.EMPTY;
            return action.simulate() ? candidate.copy() : target.drain(candidate, FluidAction.EXECUTE);
        }
        private boolean valid(IFluidHandler target, int tank) { return target != null && tank >= 0 && tank < target.getTanks(); }
    }
}
