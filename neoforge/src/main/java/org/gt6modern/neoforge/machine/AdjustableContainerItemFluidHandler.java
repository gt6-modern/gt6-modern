// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** Uses the same strict tank/limit restoration as the placed adjustable container. */
public final class AdjustableContainerItemFluidHandler implements IFluidHandlerItem {
    private final ItemStack container;
    private BlockEntity entity;
    private IFluidHandler tank;
    public AdjustableContainerItemFluidHandler(ItemStack stack) { container = stack; }
    @Override public ItemStack getContainer() { return container; }
    @Override public int getTanks() { return 1; }
    private boolean reload() {
        if (!(container.getItem() instanceof BlockItem item)) return false;
        if (item.getBlock() instanceof MeasuringPotBlock) {
            var pot = new MeasuringPotBlockEntity(BlockPos.ZERO, item.getBlock().defaultBlockState());
            entity = pot; tank = pot.fluidHandler(Direction.UP);
            return pot.loadFromItem(container);
        }
        if (item.getBlock() instanceof BarometerGasCylinderBlock) {
            var cylinder = new BarometerGasCylinderBlockEntity(BlockPos.ZERO, item.getBlock().defaultBlockState());
            entity = cylinder; tank = cylinder.fluidHandler(Direction.UP);
            return cylinder.loadFromItem(container);
        }
        return false;
    }
    public static boolean isValidPlacementState(ItemStack stack) {
        var handler = new AdjustableContainerItemFluidHandler(stack);
        return handler.reload() && (stack.getCount() == 1 || handler.tank.getFluidInTank(0).isEmpty());
    }
    @Override public FluidStack getFluidInTank(int index) { check(index); return reload() ? tank.getFluidInTank(0) : FluidStack.EMPTY; }
    @Override public int getTankCapacity(int index) { check(index); return reload() ? tank.getTankCapacity(0) : 0; }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        check(index); return container.getCount() == 1 && reload() && tank.isFluidValid(0, stack);
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        if (container.getCount() != 1 || !reload()) return 0;
        int amount = tank.fill(stack, action);
        if (amount > 0 && action.execute()) save();
        return amount;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        if (container.getCount() != 1 || !reload()) return FluidStack.EMPTY;
        var result = tank.drain(stack, action);
        if (!result.isEmpty() && action.execute()) save();
        return result;
    }
    @Override public FluidStack drain(int maximum, FluidAction action) {
        if (container.getCount() != 1 || !reload()) return FluidStack.EMPTY;
        var result = tank.drain(maximum, action);
        if (!result.isEmpty() && action.execute()) save();
        return result;
    }
    private void save() {
        if (entity instanceof MeasuringPotBlockEntity pot) pot.writeToItem(container);
        else ((BarometerGasCylinderBlockEntity) entity).writeToItem(container);
    }
    static boolean read(ItemStack stack, String dataKey, String typeId, String machineId, Consumer<CompoundTag> load) {
        var custom = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (custom == null) return true;
        var root = custom.copyTag();
        if (!root.contains("id", Tag.TAG_STRING) || !root.getString("id").equals(typeId)
            || !root.contains(dataKey, Tag.TAG_COMPOUND)) return false;
        var data = root.getCompound(dataKey);
        if (!data.contains("machine_id", Tag.TAG_STRING) || !data.getString("machine_id").equals(machineId)) return false;
        try { load.accept(data); return true; }
        catch (IllegalArgumentException rejected) { return false; }
    }
    static void write(ItemStack stack, BlockEntity entity, String dataKey, String machineId, CompoundTag data, boolean filled) {
        var root = new CompoundTag();
        root.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()).toString());
        data.putString("machine_id", machineId);
        root.put(dataKey, data);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(root));
        stack.set(DataComponents.MAX_STACK_SIZE, filled ? 1 : 16);
    }
    private static void check(int index) { if (index != 0) throw new IndexOutOfBoundsException(index); }
}
