// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BarometerGasCylinderDefinition;
import org.gt6modern.core.machine.BarometerGasCylinderState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-owned adjustable limit, proof policy and one-tank state for a placed cylinder. */
public final class BarometerGasCylinderBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_barometer_gas_cylinder";
    private static final String MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final BarometerGasCylinderDefinition definition;
    private final BarometerGasCylinderState state = new BarometerGasCylinderState();
    private final BarometerGasCylinderFluidTank tank;

    public BarometerGasCylinderBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BAROMETER_GAS_CYLINDER.get(), pos, blockState);
        BarometerGasCylinderBlock block = (BarometerGasCylinderBlock) blockState.getBlock();
        machineId = block.machineId();
        definition = BarometerGasCylinderDefinition.byLegacyId(block.legacyId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Unknown barometer gas cylinder legacy id: " + block.legacyId()
            ));
        tank = new BarometerGasCylinderFluidTank(
            state, stack -> BarometerGasCylinderFluidPolicy.allows(definition, stack), this::setChanged
        );
    }

    public NamespacedId machineId() { return machineId; }
    public void writeToItem(net.minecraft.world.item.ItemStack stack) {
        AdjustableContainerItemFluidHandler.write(stack, this, DATA, machineId.toString(), tank.save(), state.contents().isPresent());
    }
    public boolean loadFromItem(net.minecraft.world.item.ItemStack stack) {
        boolean loaded = AdjustableContainerItemFluidHandler.read(stack, DATA, "gt6modern:barometer_gas_cylinder", machineId.toString(), tank::load);
        if (loaded) setChanged();
        return loaded;
    }
    public BarometerGasCylinderDefinition definition() { return definition; }
    public BarometerGasCylinderState state() { return state; }
    /** All physical faces are usable; unsided automation remains deliberately unavailable. */
    public IFluidHandler fluidHandler(Direction side) { return side == null ? null : tank; }

    public long adjustLimit(boolean horizontalFace, boolean holdingItem, double hitY, boolean sneaking) {
        long before = state.limitMb();
        long result = state.adjustFromHit(horizontalFace, holdingItem, hitY, sneaking);
        if (before != result) setChanged();
        return result;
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
                throw new IllegalArgumentException("Wrong barometer gas cylinder machine id");
            }
            tank.load(data, registries);
        } catch (IllegalArgumentException ignored) {
            // Fail closed: keep the freshly constructed or current valid state untouched.
        }
    }
}
