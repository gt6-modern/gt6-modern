// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeSteamEngine;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class BronzeSteamEngineBlockEntityTest {
    @Test
    void onlyBackCapabilityAcceptsSteamAndServerTickConvertsIt() {
        BronzeSteamEngineBlockEntity engine = engineFacing(Direction.NORTH);
        IFluidHandler back = engine.fluidHandler(Direction.SOUTH);

        assertNull(engine.fluidHandler(Direction.NORTH));
        assertNotNull(engine.fluidHandler(Direction.EAST));
        IFluidHandler sideOutput = engine.fluidHandler(Direction.UP);
        assertNotNull(sideOutput);
        assertEquals(
            0,
            back.fill(
                new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 200),
                IFluidHandler.FluidAction.EXECUTE
            )
        );
        assertEquals(
            200,
            back.fill(
                new FluidStack(Gt6Fluids.STEAM.get(), 200),
                IFluidHandler.FluidAction.EXECUTE
            )
        );

        engine.tickServer();

        assertEquals(1, engine.observedServerTicks());
        assertEquals(50, engine.engine().storedKineticUnits());
        assertEquals(0, engine.engine().steamTank().amountMb());
        assertEquals(1, engine.engine().condensateTank().amountMb());
        assertTrue(back.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(
            1,
            sideOutput.drain(1, IFluidHandler.FluidAction.EXECUTE).getAmount()
        );
        assertEquals(
            0,
            sideOutput.fill(
                new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 1),
                IFluidHandler.FluidAction.EXECUTE
            )
        );
    }

    @Test
    void stoppedEngineRejectsInputAndDoesNotConvert() {
        BronzeSteamEngineBlockEntity engine = engineFacing(Direction.EAST);
        IFluidHandler back = engine.fluidHandler(Direction.WEST);
        back.fill(
            new FluidStack(Gt6Fluids.STEAM.get(), 200),
            IFluidHandler.FluidAction.EXECUTE
        );
        engine.engine().setStopped(true);

        assertNull(engine.fluidHandler(Direction.WEST));
        assertNotNull(engine.fluidHandler(Direction.UP));
        engine.tickServer();
        assertEquals(0, engine.engine().storedKineticUnits());
        assertEquals(200, engine.engine().steamTank().amountMb());
    }

    @Test
    void validatedControlMutationOnlyChangesStoppedState() {
        BronzeSteamEngineBlockEntity engine = engineFacing(Direction.NORTH);
        engine.fluidHandler(Direction.SOUTH).fill(
            new FluidStack(Gt6Fluids.STEAM.get(), 200),
            IFluidHandler.FluidAction.EXECUTE
        );
        long steamBefore = engine.engine().steamTank().amountMb();
        long kineticBefore = engine.engine().storedKineticUnits();

        assertTrue(engine.toggleStoppedByPlayer());
        assertFalse(engine.toggleStoppedByPlayer());
        assertEquals(steamBefore, engine.engine().steamTank().amountMb());
        assertEquals(kineticBefore, engine.engine().storedKineticUnits());

        assertTrue(engine.toggleStoppedByPlayer());
        BronzeSteamEngineBlockEntity restored = engineFacing(Direction.NORTH);
        restored.loadMachineData(engine.saveMachineData());
        assertTrue(restored.engine().stopped());
        assertEquals(steamBefore, restored.engine().steamTank().amountMb());
        assertEquals(kineticBefore, restored.engine().storedKineticUnits());
    }

    @Test
    void machineStateRoundTripsWithoutRepeatingSteamConsumption() {
        BronzeSteamEngineBlockEntity original = engineFacing(Direction.NORTH);
        original.fluidHandler(Direction.SOUTH).fill(
            new FluidStack(Gt6Fluids.STEAM.get(), 250),
            IFluidHandler.FluidAction.EXECUTE
        );
        original.tickServer();
        CompoundTag saved = original.saveMachineData();

        BronzeSteamEngineBlockEntity restored = engineFacing(Direction.NORTH);
        restored.loadMachineData(saved);
        assertEquals(original.engine().snapshot(), restored.engine().snapshot());
        restored.tickServer();
        assertEquals(50, restored.engine().storedKineticUnits());
        assertEquals(50, restored.engine().steamTank().amountMb());
        assertEquals(1, restored.engine().condensateTank().amountMb());

        CompoundTag malformed = saved.copy();
        malformed.remove("steam_tank");
        assertThrows(IllegalArgumentException.class, () -> restored.loadMachineData(malformed));

        CompoundTag oldSchema = saved.copy();
        oldSchema.putInt("schema_version", 2);
        oldSchema.remove("condensate_tank");
        BronzeSteamEngineBlockEntity migrated = engineFacing(Direction.NORTH);
        migrated.loadMachineData(oldSchema);
        assertEquals(0, migrated.engine().condensateTank().amountMb());
    }

    @Test
    void clientUpdateTagContainsOnlyTheBoundedEnergyBand() {
        BronzeSteamEngineBlockEntity engine = engineFacing(Direction.NORTH);
        engine.fluidHandler(Direction.SOUTH).fill(
            new FluidStack(Gt6Fluids.STEAM.get(), 3_000),
            IFluidHandler.FluidAction.EXECUTE
        );
        engine.tickServer();

        CompoundTag update = engine.getUpdateTag(null);
        assertEquals(1, update.size());
        assertEquals(1, update.getInt("gt6modern_visual_energy_band"));

        BronzeSteamEngineBlockEntity clientMirror = engineFacing(Direction.NORTH);
        clientMirror.handleUpdateTag(update, null);
        assertEquals(1, clientMirror.synchronizedVisualEnergyBand());

        // NeoForge live BlockEntity packets call loadWithComponents/loadAdditional
        // by default, while initial chunk tags call handleUpdateTag.
        BronzeSteamEngineBlockEntity livePacketMirror = engineFacing(Direction.NORTH);
        livePacketMirror.loadAdditional(update, null);
        assertEquals(1, livePacketMirror.synchronizedVisualEnergyBand());

        CompoundTag malformed = new CompoundTag();
        malformed.putInt("gt6modern_visual_energy_band", 32);
        clientMirror.handleUpdateTag(malformed, null);
        assertEquals(0, clientMirror.synchronizedVisualEnergyBand());
    }

    private static BronzeSteamEngineBlockEntity engineFacing(Direction facing) {
        return new BronzeSteamEngineBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(
                HorizontalDirectionalBlock.FACING,
                facing
            )
        );
    }
}
