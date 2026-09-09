// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.worldgen.TreeProductCycle;
import org.gt6modern.core.worldgen.TreeProductRules;
import org.gt6modern.neoforge.machine.FluidTapHost;
import org.gt6modern.neoforge.machine.FluidTapTransactionalSource;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Loaded-tree regeneration and single-owner harvest state, including transactional sap tapping. */
public final class TreeHoleBlockEntity extends BlockEntity implements FluidTapHost {
    private TreeProductCycle cycle = new TreeProductCycle(0, false);
    private int remaining;
    private boolean sessionOpen;
    private final TreeProductRules.Type type;

    public TreeHoleBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TREE_HOLE.get(), pos, state);
        type = ((TreeHoleBlock) state.getBlock()).type();
    }
    public TreeProductCycle cycle() { return cycle; }
    public TreeProductRules.Type type() { return type; }
    public boolean available(Direction side) {
        return !sessionOpen && remaining == 250 && cycle.available()
            && side == getBlockState().getValue(TreeHoleBlock.FACING);
    }
    public boolean extract(Direction side) {
        if (!available(side)) return false;
        cycle = cycle.harvest(); remaining = 0; changed(); return true;
    }
    public ItemStack resinItem() {
        return type == TreeProductRules.Type.RUBBER
            ? new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                "gt6modern:standalone_multi_item_food_12050"))) : ItemStack.EMPTY;
    }
    public FluidStack resinFluid() {
        // Rubber sap was never created by GT6 Loader_Fluids; resolve only if externally present.
        var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", type.fluidName()));
        if (type == TreeProductRules.Type.RUBBER && fluid == Fluids.EMPTY) {
            for (var id : BuiltInRegistries.FLUID.keySet()) {
                if (id.getPath().equals(type.fluidName())) {
                    fluid = BuiltInRegistries.FLUID.get(id); break;
                }
            }
        }
        return fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, 250);
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, TreeHoleBlockEntity hole) {
        if (level.isClientSide) return;
        int leaves = !hole.sessionOpen && !hole.cycle.available() && hole.cycle.elapsed() == 599 ? hole.countCanopy() : 0;
        TreeProductCycle next = hole.cycle.advance(hole.type, leaves, level.random::nextInt);
        if (!hole.cycle.available() && next.available()) hole.remaining = 250;
        hole.cycle = next;
        hole.changed();
    }
    private int countCanopy() {
        if (level == null || !level.isAreaLoaded(worldPosition, 3)) return 0;
        Block log = Gt6Blocks.decorBlock(type.species().logBlock());
        Block leaves = Gt6Blocks.decorBlock(type.species().leavesBlock());
        int top = worldPosition.getY() + 1;
        int trunk = 0;
        for (int distance = 1; distance < type.scanLimit(); distance++) {
            BlockState candidate = level.getBlockState(worldPosition.above(distance));
            // D140: correct the legacy block!=log && meta!=species air/meta-zero bug.
            if (!candidate.is(log) || !candidate.hasProperty(RotatedPillarBlock.AXIS)
                    || candidate.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y) break;
            top++; trunk++;
        }
        if (trunk == 0) return 0;
        int count = 0;
        for (var probe : TreeProductRules.probes(type)) {
            BlockPos at = new BlockPos(worldPosition.getX() + probe.x(), top + probe.y(), worldPosition.getZ() + probe.z());
            BlockState candidate = level.getBlockState(at);
            if (candidate.is(leaves) && candidate.hasProperty(Gt6LeavesBlock.PERSISTENT)
                    && !candidate.getValue(Gt6LeavesBlock.PERSISTENT)) count++;
        }
        return count;
    }
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide && !isRemoved()) {
            BlockState state = getBlockState();
            if (state.getValue(TreeHoleBlock.PRODUCT) != cycle.available()) {
                level.setBlock(worldPosition, state.setValue(TreeHoleBlock.PRODUCT, cycle.available()), Block.UPDATE_CLIENTS);
            }
        }
    }
    @Override public void onLoad() {
        super.onLoad();
        if (level != null && type == TreeProductRules.Type.RUBBER) TreeHolePlacement.register(level, worldPosition);
    }
    @Override public void setRemoved() {
        if (level != null && type == TreeProductRules.Type.RUBBER) TreeHolePlacement.unregister(level, worldPosition);
        super.setRemoved();
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var data = new CompoundTag();
        data.putInt("schema", 1); data.putInt("legacy_id", type.legacyId());
        data.putInt("elapsed", cycle.elapsed()); data.putInt("remaining", remaining);
        tag.put("gt6modern_tree_product", data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_tree_product", Tag.TAG_COMPOUND)) return;
        var data = tag.getCompound("gt6modern_tree_product");
        for (String key : new String[] {"schema", "legacy_id", "elapsed", "remaining"}) {
            if (!data.contains(key, Tag.TAG_INT)) return;
        }
        if (data.getInt("schema") != 1 || data.getInt("legacy_id") != type.legacyId()) return;
        int amount = data.getInt("remaining");
        if (amount < 0 || amount > 250 || type == TreeProductRules.Type.RUBBER && amount != 0 && amount != 250) return;
        try {
            var restored = new TreeProductCycle(data.getInt("elapsed"), amount > 0);
            // Legacy mTimer belongs to one loaded instance; only product readiness persists.
            // Validate the old schema field above, but never resume that instance's phase.
            cycle = new TreeProductCycle(0, restored.available()); remaining = amount;
        } catch (IllegalArgumentException ignored) { /* Preserve valid state atomically. */ }
    }
    @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        // Fluid-only bridge: rubber's solid resin belongs to hand/SapBag collection.
        if (level == null || level.isClientSide || isRemoved() || sessionOpen
                || type == TreeProductRules.Type.RUBBER || remaining == 0
                || side != getBlockState().getValue(TreeHoleBlock.FACING)) return null;
        sessionOpen = true;
        return new SapSession();
    }
    private final class SapSession implements FluidTapTransactionalSource {
        private final int opening = remaining;
        private boolean closed;
        private void requireOpen() {
            if (closed || !sessionOpen || isRemoved()) throw new IllegalStateException("closed sap session");
        }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { requireOpen(); return resinFluid().copyWithAmount(remaining); }
        @Override public int getTankCapacity(int tank) { return 250; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack stack, IFluidHandler.FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack stack, IFluidHandler.FluidAction action) {
            requireOpen();
            return FluidStack.isSameFluidSameComponents(stack, resinFluid()) ? drain(stack.getAmount(), action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int maximum, IFluidHandler.FluidAction action) {
            requireOpen();
            int amount = Math.min(Math.max(0, maximum), remaining);
            if (amount == 0) return FluidStack.EMPTY;
            var result = resinFluid().copyWithAmount(amount);
            if (action.execute()) { remaining -= amount; cycle = new TreeProductCycle(cycle.elapsed(), remaining > 0); changed(); }
            return result;
        }
        @Override public void restoreExactly(FluidStack stack) {
            requireOpen();
            if (stack.isEmpty() || !FluidStack.isSameFluidSameComponents(stack, resinFluid())
                    || stack.getAmount() > opening - remaining) throw new IllegalStateException("invalid sap rollback");
            remaining += stack.getAmount(); cycle = new TreeProductCycle(cycle.elapsed(), true); changed();
        }
        @Override public void close() { if (!closed) { closed = true; sessionOpen = false; } }
    }
}
