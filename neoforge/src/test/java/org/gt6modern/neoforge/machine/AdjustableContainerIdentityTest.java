// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class AdjustableContainerIdentityTest {
    @Test void allEightKeepFullIdentityAcrossFreshEntitySaveLoadAndRejectComponentMixing() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var hydrogen = Gt6Fluids.source(Gt6Fluids.catalog().resolveLegacyName("hydrogen").orElseThrow().id()).get();
        for (int id : new int[]{32738,32743,32744,32077,32055,32056,32057,32078}) {
            var entity = entity(id);
            var input = new FluidStack(entity instanceof MeasuringPotBlockEntity ? Fluids.WATER : hydrogen, 500);
            input.set(DataComponents.CUSTOM_NAME, Component.literal("Full adjustable identity"));
            assertEquals(500, handler(entity).fill(input, IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, handler(entity).fill(new FluidStack(input.getFluid(), 100), IFluidHandler.FluidAction.EXECUTE),
                "Different fluid components were merged for " + id);
            var restored = entity(id);
            restored.loadWithComponents(entity.saveWithFullMetadata(registries), registries);
            var drained = handler(restored).drain(500, IFluidHandler.FluidAction.EXECUTE);
            assertEquals(500, drained.getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(input, drained), "Save erased complete identity for " + id);
        }
    }
    @Test void measuringPotFunnelAndTapPreserveFullIdentityThroughExactRollback() {
        var entity = (MeasuringPotBlockEntity) entity(32738);
        var input = new FluidStack(Fluids.WATER, 500);
        input.set(DataComponents.CUSTOM_NAME, Component.literal("Measured rollback"));
        try (var funnel = entity.openFluidFunnelTarget(Direction.UP)) {
            assertEquals(500, funnel.fill(input, false));
            assertTrue(FluidStack.isSameFluidSameComponents(input, funnel.removeExactly(input)));
        }
        assertEquals(500, handler(entity).fill(input, IFluidHandler.FluidAction.EXECUTE));
        try (var tap = entity.openFluidTapSource(Direction.NORTH)) {
            var drained = tap.drain(500, IFluidHandler.FluidAction.EXECUTE);
            assertTrue(FluidStack.isSameFluidSameComponents(input, drained));
            tap.restoreExactly(drained);
            assertEquals(500, tap.getFluidInTank(0).getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(input, tap.getFluidInTank(0)));
        }
    }
    private static IFluidHandler handler(BlockEntity entity) {
        return entity instanceof MeasuringPotBlockEntity pot ? pot.fluidHandler(Direction.UP)
            : ((BarometerGasCylinderBlockEntity) entity).fluidHandler(Direction.UP);
    }
    private static BlockEntity entity(int id) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
