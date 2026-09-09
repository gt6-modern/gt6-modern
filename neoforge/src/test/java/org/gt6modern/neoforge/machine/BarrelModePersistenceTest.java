// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BarrelModePersistenceTest {
    @Test void restoredSealBlocksBothAutomationDirectionsAndPreservesProgressInBothBarrelImplementations() {
        for (int id : new int[]{32715, 32733, 32067, 32102, 32064, 32716}) {
            var barrel = create(id);
            var tank = handler(barrel);
            assertEquals(1000, tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
            var saved = save(barrel);
            saved.put("gt6modern_barrel", operating(3, 75));
            load(barrel, saved);
            assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE), "sealed inlet " + id);
            assertTrue(tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "sealed drain " + id);
            assertEquals(1000, tank.getFluidInTank(0).getAmount());
            var roundTrip = save(barrel).getCompound("gt6modern_barrel");
            assertEquals(3, roundTrip.getInt("mode"));
            assertEquals(75L, roundTrip.getLong("sealed_ticks"));
        }
    }
    @Test void invalidOperatingStateCannotReplaceLiveFluid() {
        var live = create(32715);
        handler(live).fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        var empty = save(create(32715));
        empty.put("gt6modern_barrel", operating(4, 0));
        load(live, empty);
        assertEquals(1000, handler(live).getFluidInTank(0).getAmount());
    }
    private static CompoundTag operating(int mode, long progress) {
        var tag = new CompoundTag();
        tag.putInt("mode", mode);
        tag.putLong("sealed_ticks", progress);
        return tag;
    }
    private static BlockEntity create(int id) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    private static IFluidHandler handler(BlockEntity entity) {
        return entity instanceof CatalogFluidStorageBlockEntity storage ? storage.fluidHandler(Direction.UP)
            : ((BronzeDrumBlockEntity) entity).fluidHandler(Direction.UP);
    }
    private static CompoundTag save(BlockEntity entity) {
        var tag = new CompoundTag();
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        if (entity instanceof CatalogFluidStorageBlockEntity storage) storage.saveAdditional(tag, registries);
        else ((BronzeDrumBlockEntity) entity).saveAdditional(tag, registries);
        return tag;
    }
    private static void load(BlockEntity entity, CompoundTag tag) {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        if (entity instanceof CatalogFluidStorageBlockEntity storage) storage.loadAdditional(tag, registries);
        else ((BronzeDrumBlockEntity) entity).loadAdditional(tag, registries);
    }
}
