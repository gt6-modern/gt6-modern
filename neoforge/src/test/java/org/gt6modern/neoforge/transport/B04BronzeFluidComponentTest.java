// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class B04BronzeFluidComponentTest {
    private static final Component WATER_NAME = Component.literal("named-water");
    private static final Component OTHER_NAME = Component.literal("other-water");
    private static final Component STEAM_NAME = Component.literal("named-steam");

    @Test
    void namedWaterFillSimulateReadIdentityAndRejectsDifferentlyNamedWater() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        IFluidHandler north = pipe.fluidHandler(net.minecraft.core.Direction.NORTH);

        FluidStack namedWater = new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER,
            300
        );
        namedWater.set(DataComponents.CUSTOM_NAME, WATER_NAME);

        assertEquals(300, north.fill(namedWater, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(north.getFluidInTank(0).isEmpty(), "simulate must not mutate");

        assertEquals(300, north.fill(namedWater, IFluidHandler.FluidAction.EXECUTE));

        FluidStack stored = north.getFluidInTank(0);
        assertEquals(300, stored.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, stored),
            "stored components must match the offered named water");
        assertEquals(WATER_NAME, stored.get(DataComponents.CUSTOM_NAME));

        FluidStack otherNamedWater = new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER,
            100
        );
        otherNamedWater.set(DataComponents.CUSTOM_NAME, OTHER_NAME);

        assertEquals(0,
            north.fill(otherNamedWater, IFluidHandler.FluidAction.EXECUTE),
            "differently named water must be rejected");
        assertEquals(300, north.getFluidInTank(0).getAmount());
        assertEquals(WATER_NAME, north.getFluidInTank(0).get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void namedSteamTransferThroughControllerToTankRetainsIdentityAndAmount() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        IFluidHandler north = pipe.fluidHandler(net.minecraft.core.Direction.NORTH);

        FluidStack namedSteam = new FluidStack(Gt6Fluids.STEAM.get(), 400);
        namedSteam.set(DataComponents.CUSTOM_NAME, STEAM_NAME);

        assertEquals(400, north.fill(namedSteam, IFluidHandler.FluidAction.EXECUTE));

        FluidTank destination = new FluidTank(BronzeFluidPipeBlockEntity.CAPACITY_MB);
        int moved = FluidPipeTransferController.distribute(
            north,
            BronzeFluidPipeBlockEntity.CAPACITY_MB,
            BronzeFluidPipeBlockEntity.PER_CONNECTION_LIMIT_MB,
            List.of(new FluidPipeTransferEndpoint(false, destination))
        );

        assertEquals(200, moved, "the controller must move the equalized share");
        FluidStack received = destination.getFluid();
        assertEquals(200, received.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(namedSteam, received),
            "components must survive the controller transfer");
        assertEquals(STEAM_NAME, received.get(DataComponents.CUSTOM_NAME));

        FluidStack source = pipe.fluidHandler(net.minecraft.core.Direction.NORTH).getFluidInTank(0);
        assertEquals(200, source.getAmount(), "source pipe must retain the other half");
        assertTrue(FluidStack.isSameFluidSameComponents(namedSteam, source),
            "components must survive in the source");
        assertEquals(STEAM_NAME, source.get(DataComponents.CUSTOM_NAME));
        assertEquals(400, source.getAmount() + received.getAmount(),
            "source plus destination must equal the original payload");
    }

    @Test
    void namedWaterSaveAndLoadIntoNewPipeRetainsIdentity() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        IFluidHandler north = pipe.fluidHandler(net.minecraft.core.Direction.NORTH);

        FluidStack namedWater = new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER,
            500
        );
        namedWater.set(DataComponents.CUSTOM_NAME, WATER_NAME);

        assertEquals(500, north.fill(namedWater, IFluidHandler.FluidAction.EXECUTE));

        var saved = pipe.savePipeData();
        BronzeFluidPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(saved);

        FluidStack reloaded = restored.fluidHandler(net.minecraft.core.Direction.NORTH)
            .getFluidInTank(0);
        assertEquals(500, reloaded.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, reloaded),
            "save/load must retain named water components");
        assertEquals(WATER_NAME, reloaded.get(DataComponents.CUSTOM_NAME));
    }

    private static BronzeFluidPipeBlockEntity pipe(BlockPos pos) {
        return new BronzeFluidPipeBlockEntity(
            BlockEntityType.FURNACE,
            pos,
            Blocks.FURNACE.defaultBlockState()
        );
    }
}

