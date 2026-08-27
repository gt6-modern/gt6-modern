// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class PorcelainCupBlockEntityTest {
    @Test void topTapBoundaryAndItemBlockRoundTripAreLossless() {
        PorcelainCupBlock block = (PorcelainCupBlock) Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(PorcelainCupBlock.class::isInstance)
            .findFirst().orElseThrow();
        PorcelainCupBlockEntity original = new PorcelainCupBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        assertNotNull(original.fluidTapTarget(Direction.UP));
        assertNull(original.fluidTapTarget(Direction.NORTH));
        assertNotNull(original.fluidHandler(null));
        for (Direction direction : Direction.values()) {
            assertNotNull(original.fluidHandler(direction));
        }
        assertEquals(250, original.fluidHandler(Direction.NORTH).fill(
            new FluidStack(Fluids.WATER, 400), IFluidHandler.FluidAction.EXECUTE
        ));

        ItemStack dropped = new ItemStack(block);
        dropped.set(DataComponents.CUSTOM_NAME, Component.literal("keep item metadata"));
        original.writeToItem(dropped);
        assertEquals(1, dropped.getMaxStackSize());
        assertNotNull(dropped.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()));

        PorcelainCupBlockEntity restored = new PorcelainCupBlockEntity(
            new BlockPos(1, 0, 0), block.defaultBlockState()
        );
        restored.loadFromItem(dropped);
        FluidStack contents = restored.fluidHandler(Direction.UP).getFluidInTank(0);
        assertEquals(250, contents.getAmount());
        assertTrue(contents.is(Fluids.WATER));
        assertEquals(Component.literal("keep item metadata"), dropped.get(DataComponents.CUSTOM_NAME));

        ItemStack malformed = dropped.copy();
        FluidStack namedWater = new FluidStack(Fluids.WATER, 250);
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("component-bearing"));
        malformed.set(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
            net.neoforged.neoforge.fluids.SimpleFluidContent.copyOf(namedWater)
        );
        assertDoesNotThrow(() -> restored.loadFromItem(malformed));
        FluidStack afterMalformedItem = restored.fluidHandler(Direction.SOUTH).getFluidInTank(0);
        assertEquals(250, afterMalformedItem.getAmount());
        assertTrue(afterMalformedItem.is(Fluids.WATER));

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, null);
        assertEquals(250, restored.fluidHandler(Direction.DOWN).drain(
            250, IFluidHandler.FluidAction.EXECUTE
        ).getAmount());
        assertEquals(250, restored.fluidHandler(Direction.DOWN).fill(
            new FluidStack(Fluids.LAVA, 250), IFluidHandler.FluidAction.EXECUTE
        ));
        CompoundTag wrongMachine = saved.copy();
        wrongMachine.getCompound("gt6modern_porcelain_cup").putString(
            "machine_id", "gt6modern:machine/fluid_tank/32740"
        );
        restored.loadAdditional(wrongMachine, null);
        FluidStack unchanged = restored.fluidHandler(Direction.DOWN).getFluidInTank(0);
        assertEquals(250, unchanged.getAmount());
        assertTrue(unchanged.is(Fluids.LAVA));
    }
}
