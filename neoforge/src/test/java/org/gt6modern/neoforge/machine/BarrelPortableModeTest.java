// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CatalogFluidStorageDefinition;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class BarrelPortableModeTest {
    @Test void sealedItemRefusesFluidMutationAndRestoresModeAndProgressOnPlacement() {
        var stack = item(3, 75);
        var handler = new CatalogFluidStorageItemHandler(stack);
        assertEquals(0, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        var block = (CatalogFluidStorageBlock) Gt6Blocks.machineBlocks().get(id()).get();
        var placed = new CatalogFluidStorageBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        placed.loadFromItem(stack);
        assertTrue(placed.fluidHandler(Direction.UP).drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        var copied = new ItemStack(stack.getItem());
        placed.writeToItem(copied);
        var mode = copied.get(DataComponents.BLOCK_ENTITY_DATA).copyTag().getCompound("gt6modern_barrel");
        assertEquals(3, mode.getInt("mode"));
        assertEquals(75L, mode.getLong("sealed_ticks"));
    }
    @Test void invalidPortableModeFailsClosedWithoutChangingItsEncodedContents() {
        var stack = item(4, 0);
        var before = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        var handler = new CatalogFluidStorageItemHandler(stack);
        assertFalse(handler.validPlacement());
        assertEquals(0, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(before, stack.get(DataComponents.BLOCK_ENTITY_DATA));
    }
    private static ItemStack item(int mode, long progress) {
        var tank = new CatalogFluidStorageTank(CatalogFluidStorageDefinition.of(32715, 370), () -> { });
        tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(id()).get());
        var root = new CompoundTag();
        root.putString("id", "gt6modern:catalog_fluid_storage");
        root.put("gt6modern_fluid_storage", tank.save(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)));
        var operating = new CompoundTag();
        operating.putInt("mode", mode);
        operating.putLong("sealed_ticks", progress);
        root.put("gt6modern_barrel", operating);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(root));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        return stack;
    }
    private static ResourceLocation id() { return ResourceLocation.parse("gt6modern:machine/fluid_tank/32715"); }
}
