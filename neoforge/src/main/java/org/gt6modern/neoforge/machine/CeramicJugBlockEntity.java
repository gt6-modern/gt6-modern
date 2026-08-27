// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CeramicJugState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Server-owned placed state for exact legacy Ceramic Jug 32740. */
public final class CeramicJugBlockEntity extends BlockEntity implements FluidTapFillableHost {
    private static final String DATA = "gt6modern_ceramic_jug";
    private static final String MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final CeramicJugState state = new CeramicJugState();
    private final CeramicJugFluidTank tank = new CeramicJugFluidTank(
        state, this::setChanged, CeramicJugFluidPolicy::classify
    );

    public CeramicJugBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.CERAMIC_JUG.get(), pos, blockState);
        this.machineId = ((CeramicJugBlock) blockState.getBlock()).machineId();
    }

    public CeramicJugState state() { return state; }
    public IFluidHandler fluidHandler(Direction ignoredSide) { return tank; }

    @Override public IFluidHandler fluidTapTarget(Direction side) {
        return side == Direction.UP ? tank : null;
    }

    public void loadFromItem(ItemStack stack) {
        SimpleFluidContent content = stack.getOrDefault(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY
        );
        try {
            tank.loadPortable(content.copy());
            setChanged();
        } catch (IllegalArgumentException ignored) {
            // Invalid portable state must not replace live contents or interrupt placement.
        }
    }

    public void writeToItem(ItemStack stack) {
        var contents = tank.portableContents();
        if (contents.isEmpty()) {
            stack.remove(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
            stack.remove(DataComponents.MAX_STACK_SIZE);
        } else {
            stack.set(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
                SimpleFluidContent.copyOf(contents)
            );
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = tank.save(registries);
        data.putString(MACHINE_ID, machineId.toString());
        tag.put(DATA, data);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        try {
            if (!data.contains(MACHINE_ID, Tag.TAG_STRING)
                || !machineId.toString().equals(data.getString(MACHINE_ID))) {
                throw new IllegalArgumentException("Wrong ceramic jug machine id");
            }
            tank.load(data, registries);
        } catch (RuntimeException ignored) {
            // Malformed data is ignored atomically, preserving the existing live state.
        }
    }
}
