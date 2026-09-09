// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BarrelOperatingState;

/** Shared barrel mode schema and a stable capability view over the live seal state. */
final class BarrelOperatingData {
    private BarrelOperatingData() { }
    static BarrelOperatingState.Snapshot read(CompoundTag root, boolean canSeal) {
        var saved = new BarrelOperatingState.Snapshot(0, 0);
        if (root.contains("gt6modern_barrel")) {
            if (!root.contains("gt6modern_barrel", Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid barrel mode data");
            var data = root.getCompound("gt6modern_barrel");
            if (!data.contains("mode", Tag.TAG_INT) || !data.contains("sealed_ticks", Tag.TAG_LONG)) {
                throw new IllegalArgumentException("Invalid barrel mode/progress types");
            }
            saved = new BarrelOperatingState.Snapshot(data.getInt("mode"), data.getLong("sealed_ticks"));
        }
        new BarrelOperatingState(canSeal).restore(saved);
        return saved;
    }
    static void write(CompoundTag root, BarrelOperatingState state) {
        var data = new CompoundTag();
        var saved = state.snapshot();
        data.putInt("mode", saved.mode());
        data.putLong("sealed_ticks", saved.sealedTicks());
        root.put("gt6modern_barrel", data);
    }
    static IFluidHandler gate(IFluidHandler tank, BarrelOperatingState state) {
        return gate(tank, state, () -> false);
    }
    static IFluidHandler gate(IFluidHandler tank, BarrelOperatingState state,
                             java.util.function.BooleanSupplier unavailable) {
        return new IFluidHandler() {
            @Override public int getTanks() { return tank.getTanks(); }
            @Override public FluidStack getFluidInTank(int index) { return tank.getFluidInTank(index); }
            @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
            @Override public boolean isFluidValid(int index, FluidStack offered) {
                return !state.sealed() && !unavailable.getAsBoolean() && tank.isFluidValid(index, offered);
            }
            @Override public int fill(FluidStack offered, FluidAction action) { return state.sealed() || unavailable.getAsBoolean() ? 0 : tank.fill(offered, action); }
            @Override public FluidStack drain(FluidStack requested, FluidAction action) {
                return state.sealed() || unavailable.getAsBoolean() ? FluidStack.EMPTY : tank.drain(requested, action);
            }
            @Override public FluidStack drain(int amount, FluidAction action) {
                return state.sealed() || unavailable.getAsBoolean() ? FluidStack.EMPTY : tank.drain(amount, action);
            }
        };
    }
}
