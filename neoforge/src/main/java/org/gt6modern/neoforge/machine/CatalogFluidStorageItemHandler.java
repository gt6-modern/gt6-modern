// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.CatalogFluidStorageDefinition;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Per-item storage: stacked Cells keep identical contents but reject bulk fluid mutations. */
public final class CatalogFluidStorageItemHandler implements IFluidHandlerItem {
    private final ItemStack container;
    private final CatalogFluidStorageTank tank;
    private final org.gt6modern.core.machine.BarrelOperatingState operating;
    public CatalogFluidStorageItemHandler(ItemStack stack) {
        container = stack;
        tank = createTank(stack, this::save);
        operating = new org.gt6modern.core.machine.BarrelOperatingState(
            !tank.definition().cell() && !tank.definition().keepsFilter());
    }
    static CatalogFluidStorageTank createTank(ItemStack stack, Runnable changed) {
        if (stack.isEmpty() || !(stack.getItem() instanceof MachineBlockItem item)) {
            throw new IllegalArgumentException("Expected fluid storage item");
        }
        var entry = item.entry();
        var definition = CatalogFluidStorageDefinition.of(entry.legacyId(),
            RuleMaterialProfiles.require(MaterialId.parse(entry.materialId())).meltingPointKelvin());
        return new CatalogFluidStorageTank(definition, changed);
    }
    @Override public ItemStack getContainer() { return container; }
    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
    @Override public FluidStack getFluidInTank(int index) { return reload() ? tank.getFluidInTank(index) : FluidStack.EMPTY; }
    @Override public boolean isFluidValid(int index, FluidStack stack) { return reload() && !operating.sealed() && tank.isFluidValid(index, stack); }
    @Override public int fill(FluidStack stack, FluidAction action) {
        return container.getCount() == 1 && reload() && !operating.sealed() ? tank.fill(stack, action) : 0;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        return container.getCount() == 1 && reload() && !operating.sealed() ? tank.drain(stack, action) : FluidStack.EMPTY;
    }
    @Override public FluidStack drain(int amount, FluidAction action) {
        return container.getCount() == 1 && reload() && !operating.sealed() ? tank.drain(amount, action) : FluidStack.EMPTY;
    }
    public boolean validPlacement() { return reload(); }
    private void save() { write(container, tank, operating); }
    private boolean reload() {
        try { operating.restore(read(container, tank)); return true; }
        catch (RuntimeException ignored) { return false; }
    }
    static org.gt6modern.core.machine.BarrelOperatingState.Snapshot read(ItemStack stack, CatalogFluidStorageTank tank) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Empty fluid storage item");
        var encoded = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (encoded != null) {
            CompoundTag root = encoded.copyTag();
            if (tank.definition().cell() && root.contains("gt6modern_barrel")) {
                throw new IllegalArgumentException("A Cell cannot contain barrel operating data");
            }
            var mode = BarrelOperatingData.read(root, !tank.definition().cell() && !tank.definition().keepsFilter());
            if (!root.contains("gt6modern_fluid_storage", Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Invalid portable storage data");
            }
            CompoundTag data = root.getCompound("gt6modern_fluid_storage");
            if (!tank.definition().cell() && data.getLong("amount_mb") > 0
                && (stack.getCount() != 1 || stack.getMaxStackSize() != 1)) {
                throw new IllegalArgumentException("Stacked filled barrel");
            }
            tank.load(data, registries());
            return mode;
        } else {
            // Existing small-container component input retains its complete FluidStack identity.
            var old = stack.getOrDefault(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY).copy();
            if (!tank.definition().cell() && !old.isEmpty() && stack.getCount() != 1) {
                throw new IllegalArgumentException("Stacked filled barrel");
            }
            tank.loadPortable(old);
            return new org.gt6modern.core.machine.BarrelOperatingState.Snapshot(0, 0);
        }
    }
    static void write(ItemStack stack, CatalogFluidStorageTank tank) {
        write(stack, tank, new org.gt6modern.core.machine.BarrelOperatingState(
            !tank.definition().cell() && !tank.definition().keepsFilter()));
    }
    static void write(ItemStack stack, CatalogFluidStorageTank tank,
                      org.gt6modern.core.machine.BarrelOperatingState operating) {
        CompoundTag root = new CompoundTag();
        root.putString("id", "gt6modern:catalog_fluid_storage");
        root.put("gt6modern_fluid_storage", tank.save(registries()));
        if (!tank.definition().cell()) BarrelOperatingData.write(root, operating);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(root));
        stack.remove(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
        if (!tank.definition().cell() && !tank.getFluidInTank(0).isEmpty()) stack.set(DataComponents.MAX_STACK_SIZE, 1);
        else stack.set(DataComponents.MAX_STACK_SIZE, tank.definition().cell() ? 64 : 16);
    }
    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
