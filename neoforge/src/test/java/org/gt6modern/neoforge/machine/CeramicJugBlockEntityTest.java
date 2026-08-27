// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class CeramicJugBlockEntityTest {
    @Test void shapeAccessPortableComponentsAndMachineBoundPersistenceAreExact() {
        CeramicJugBlock block = (CeramicJugBlock) Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(CeramicJugBlock.class::isInstance)
            .findFirst().orElseThrow();
        var bounds = block.getShape(
            block.defaultBlockState(), null, BlockPos.ZERO, CollisionContext.empty()
        ).bounds();
        assertEquals(3.0 / 16.0, bounds.minX);
        assertEquals(3.0 / 16.0, bounds.minZ);
        assertEquals(13.0 / 16.0, bounds.maxX);
        assertEquals(13.0 / 16.0, bounds.maxZ);
        assertEquals(14.0 / 16.0, bounds.maxY);

        CeramicJugBlockEntity original = new CeramicJugBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        assertNotNull(original.fluidHandler(null));
        for (Direction direction : Direction.values()) {
            assertNotNull(original.fluidHandler(direction));
        }
        assertNotNull(original.fluidTapTarget(Direction.UP));
        assertNull(original.fluidTapTarget(Direction.NORTH));

        FluidStack named = new FluidStack(Fluids.WATER, 2_000);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("jug contents"));
        assertEquals(2_000, original.fluidHandler(Direction.NORTH).fill(
            named, IFluidHandler.FluidAction.EXECUTE
        ));
        ItemStack dropped = new ItemStack(block);
        original.writeToItem(dropped);
        assertEquals(1, dropped.get(DataComponents.MAX_STACK_SIZE));
        assertNotNull(dropped.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()));

        CeramicJugBlockEntity restored = new CeramicJugBlockEntity(
            new BlockPos(1, 0, 0), block.defaultBlockState()
        );
        restored.loadFromItem(dropped);
        FluidStack itemRestored = restored.fluidHandler(Direction.SOUTH).getFluidInTank(0);
        assertEquals(2_000, itemRestored.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(named, itemRestored));

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, registries());
        assertEquals(2_000, restored.fluidHandler(Direction.DOWN).drain(
            2_000, IFluidHandler.FluidAction.EXECUTE
        ).getAmount());
        assertEquals(2_000, restored.fluidHandler(Direction.DOWN).fill(
            new FluidStack(Fluids.LAVA, 2_000), IFluidHandler.FluidAction.EXECUTE
        ));
        CompoundTag wrongMachine = saved.copy();
        wrongMachine.getCompound("gt6modern_ceramic_jug").putString(
            "machine_id", "gt6modern:machine/fluid_tank/32739"
        );
        restored.loadAdditional(wrongMachine, registries());
        FluidStack unchanged = restored.fluidHandler(Direction.UP).getFluidInTank(0);
        assertEquals(2_000, unchanged.getAmount());
        assertTrue(unchanged.is(Fluids.LAVA));

        CompoundTag malformedFluid = saved.copy();
        malformedFluid.getCompound("gt6modern_ceramic_jug")
            .getCompound("contents")
            .putString("id", "gt6modern:not_a_fluid");
        restored.loadAdditional(malformedFluid, registries());
        FluidStack stillUnchanged = restored.fluidHandler(Direction.UP).getFluidInTank(0);
        assertEquals(2_000, stillUnchanged.getAmount());
        assertTrue(stillUnchanged.is(Fluids.LAVA));
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
