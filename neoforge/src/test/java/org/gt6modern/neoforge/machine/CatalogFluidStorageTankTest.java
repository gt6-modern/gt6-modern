// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CatalogFluidStorageDefinition;
import org.junit.jupiter.api.Test;

class CatalogFluidStorageTankTest {
    @Test void emptyLogisticsBarrelRetainsItsComponentFilterAcrossSave() {
        var definition = CatalogFluidStorageDefinition.of(32072, 2000);
        var tank = new CatalogFluidStorageTank(definition, () -> { });
        var named = new FluidStack(Fluids.WATER, 1000);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("logistics identity"));
        assertEquals(1000, tank.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE));
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var restored = new CatalogFluidStorageTank(definition, () -> { });
        restored.load(tank.save(registries), registries);
        assertEquals(0, restored.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, restored.fill(named, IFluidHandler.FluidAction.EXECUTE));
        var normal = new CatalogFluidStorageTank(CatalogFluidStorageDefinition.of(32715, 2000), () -> { });
        assertEquals(1000, normal.fill(named, IFluidHandler.FluidAction.EXECUTE));
        normal.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(1000, normal.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
    }

    @Test void infinitySaveRestoresAllTenBillionWithComponentsAndRejectsCorruptionAtomically() {
        var definition = CatalogFluidStorageDefinition.of(32067, 1000); // explicit source override, not derived temperature.
        var original = new CatalogFluidStorageTank(definition, () -> { });
        var named = new FluidStack(Fluids.WATER, Integer.MAX_VALUE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("long storage identity"));
        long filled = 0;
        for (int i = 0; i < 5; i++) filled += original.fill(named, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(10_000_000_000L, filled);
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var saved = original.save(registries);
        assertEquals(10_000_000_000L, saved.getLong("amount_mb"));
        var restored = new CatalogFluidStorageTank(definition, () -> { });
        restored.load(saved, registries);
        assertTrue(FluidStack.isSameFluidSameComponents(named, restored.getFluidInTank(0)));
        var oversized = saved.copy();
        oversized.putLong("amount_mb", 10_000_000_001L);
        assertThrows(IllegalArgumentException.class, () -> restored.load(oversized, registries));
        var future = saved.copy();
        future.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> restored.load(future, registries));
        var different = saved.copy();
        different.putString("machine_id", "gt6modern:machine/fluid_tank/32611");
        assertThrows(IllegalArgumentException.class, () -> restored.load(different, registries));
        long drained = 0;
        for (int i = 0; i < 5; i++) drained += restored.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount();
        assertEquals(filled, drained);
        assertTrue(restored.getFluidInTank(0).isEmpty());
    }

    @Test void cellTemperatureIsInclusiveAndBarrelTemperatureIsStrict() {
        var cell = CatalogFluidStorageDefinition.of(32611, 2000);
        var barrel = CatalogFluidStorageDefinition.of(32715, 2000); // explicit 370K plastic source override.
        var fluid = new org.gt6modern.core.machine.CeramicJugFluid(
            org.gt6modern.core.fluid.FluidId.parse("minecraft:water"), 1000,
            org.gt6modern.core.machine.CeramicJugFluid.Phase.LIQUID, false, false, false, false, 1950, "");
        assertTrue(cell.accepts(fluid, true));
        assertFalse(CatalogFluidStorageDefinition.of(32611, 1999).accepts(fluid, true));
        var atPlasticBoundary = new org.gt6modern.core.machine.CeramicJugFluid(fluid.fluidId(), 1000,
            fluid.phase(), false, false, false, false, 370, "");
        assertFalse(barrel.accepts(atPlasticBoundary, true));
    }
}
