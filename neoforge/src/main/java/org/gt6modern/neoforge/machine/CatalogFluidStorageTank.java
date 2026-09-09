// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.machine.CatalogFluidStorageDefinition;
import org.gt6modern.core.machine.CatalogFluidStorageState;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Full component identity with long stored amounts and bounded NeoForge transfer views. */
final class CatalogFluidStorageTank implements IFluidHandler {
    private final CatalogFluidStorageState state;
    private final Runnable changed;
    private FluidStack identity = FluidStack.EMPTY;
    CatalogFluidStorageTank(CatalogFluidStorageDefinition definition, Runnable changed) {
        state = new CatalogFluidStorageState(definition);
        this.changed = changed;
    }
    CatalogFluidStorageDefinition definition() { return state.definition(); }
    long storedAmountMb() { return state.contents().map(value -> value.amountMb()).orElse(0L); }
    void applyRecipeOutput(org.gt6modern.core.fluid.FluidVolume output) {
        var next = new FluidStack(Gt6Fluids.source(output.fluidId()).get(), 1);
        var classified = CeramicJugFluidPolicy.classify(next).orElseThrow().withAmount(output.amountMb());
        state.restore(classified, simple(next));
        identity = next;
        changed.run();
    }
    void clearEmptyFilter() {
        if (state.contents().isPresent()) throw new IllegalStateException("Cannot clear the identity of a filled barrel");
        state.restore(null, null, true);
        identity = FluidStack.EMPTY;
        changed.run();
    }
    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putString("machine_id", "gt6modern:machine/fluid_tank/" + state.definition().legacyId());
        tag.putLong("amount_mb", state.contents().map(value -> value.amountMb()).orElse(0L));
        tag.put("contents", identity.saveOptional(registries));
        return tag;
    }
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != 1
            || !tag.contains("machine_id", Tag.TAG_STRING)
            || !tag.getString("machine_id").equals("gt6modern:machine/fluid_tank/" + state.definition().legacyId())
            || !tag.contains("amount_mb", Tag.TAG_LONG) || !tag.contains("contents", Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Invalid fluid storage schema");
        }
        long amount = tag.getLong("amount_mb");
        CompoundTag encoded = tag.getCompound("contents");
        FluidStack restored = encoded.isEmpty() ? FluidStack.EMPTY
            : FluidStack.parse(registries, encoded).orElseThrow(() -> new IllegalArgumentException("Invalid stored fluid identity"));
        if (amount < 0 || amount > state.definition().capacityMb() || amount > 0 && restored.isEmpty()
            || amount == 0 && !restored.isEmpty() && !state.definition().keepsFilter()
            || !restored.isEmpty() && restored.getAmount() != 1) throw new IllegalArgumentException("Invalid stored fluid amount");
        var classified = restored.isEmpty() ? null : CeramicJugFluidPolicy.classify(restored).orElseThrow();
        var fluid = amount == 0 ? null : classified.withAmount(amount);
        state.restore(fluid, state.definition().keepsFilter() ? classified : null, restored.isEmpty() || simple(restored));
        identity = restored.copy();
    }
    void loadPortable(FluidStack restored) {
        var fluid = restored.isEmpty() ? null : CeramicJugFluidPolicy.classify(restored).orElseThrow();
        state.restore(fluid, restored.isEmpty() || simple(restored));
        identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
    }
    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int index) {
        check(index);
        return (int) Math.min(Integer.MAX_VALUE, state.definition().capacityMb());
    }
    @Override public FluidStack getFluidInTank(int index) {
        check(index);
        return state.contents().map(value -> identity.copyWithAmount((int) Math.min(Integer.MAX_VALUE, value.amountMb())))
            .orElse(FluidStack.EMPTY);
    }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        check(index);
        return CeramicJugFluidPolicy.classify(stack)
            .filter(fluid -> state.definition().accepts(fluid, simple(stack))).isPresent()
            && (identity.isEmpty() || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    @Override public int fill(FluidStack offered, FluidAction action) {
        if (!isFluidValid(0, offered)) return 0;
        long accepted = state.insert(CeramicJugFluidPolicy.classify(offered).orElseThrow(), simple(offered), action.simulate());
        if (accepted > 0 && action.execute()) {
            identity = offered.copyWithAmount(1);
            changed.run();
        }
        return Math.toIntExact(accepted);
    }
    @Override public FluidStack drain(FluidStack requested, FluidAction action) {
        if (requested == null || requested.isEmpty() || identity.isEmpty()
            || !FluidStack.isSameFluidSameComponents(identity, requested)) return FluidStack.EMPTY;
        return drain(requested.getAmount(), action);
    }
    @Override public FluidStack drain(int requested, FluidAction action) {
        if (requested <= 0 || identity.isEmpty()) return FluidStack.EMPTY;
        long amount = state.extract(requested, action.simulate());
        if (amount == 0) return FluidStack.EMPTY;
        FluidStack drained = identity.copyWithAmount(Math.toIntExact(amount));
        if (action.execute()) {
            if (state.contents().isEmpty() && !state.definition().keepsFilter()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return drained;
    }
    private static boolean simple(FluidStack stack) {
        return stack.is(Fluids.WATER) || Gt6Fluids.idOf(stack.getFluid()).flatMap(Gt6Fluids.catalog()::get)
            .map(entry -> entry.definition().hasTag(FluidTag.gt6Modern("legacy/simple"))).orElse(false);
    }
    private static void check(int index) {
        if (index != 0) throw new IndexOutOfBoundsException("Fluid tank " + index);
    }
}
