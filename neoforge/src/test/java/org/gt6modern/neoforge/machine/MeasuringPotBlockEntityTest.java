// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MeasuringPotBlockEntityTest {
    @Test
    void topPortAndHalfHeightShapeAreLiteralPlatformContracts() {
        MeasuringPotBlock block = (MeasuringPotBlock) Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(MeasuringPotBlock.class::isInstance)
            .findFirst().orElseThrow();
        MeasuringPotBlockEntity pot = new MeasuringPotBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(pot.fluidHandler(Direction.UP));
        for (Direction side : new Direction[] {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            assertNull(pot.fluidHandler(side));
        }
        var bounds = block.getShape(block.defaultBlockState(), null, BlockPos.ZERO, null).bounds();
        assertEquals(4.0 / 16.0, bounds.minX);
        assertEquals(0.0, bounds.minY);
        assertEquals(4.0 / 16.0, bounds.minZ);
        assertEquals(12.0 / 16.0, bounds.maxX);
        assertEquals(8.0 / 16.0, bounds.maxY);
        assertEquals(12.0 / 16.0, bounds.maxZ);
    }

    @Test
    void blockEntityRestoreIsAtomicForMachineSchemaAndFluidIdentity() {
        MeasuringPotBlockEntity original = pot();
        original.fluidHandler(Direction.UP).fill(new FluidStack(Fluids.LAVA, 800), IFluidHandler.FluidAction.EXECUTE);
        original.state().setLimit(100);
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, null);

        MeasuringPotBlockEntity restored = pot();
        restored.loadAdditional(saved, null);
        assertEquals(100, restored.state().limitMb());
        assertTrue(restored.fluidHandler(Direction.UP).getFluidInTank(0).is(Fluids.LAVA));
        assertEquals(800, restored.fluidHandler(Direction.UP).getFluidInTank(0).getAmount());

        CompoundTag wrongMachine = saved.copy();
        wrongMachine.getCompound("gt6modern_measuring_pot").putString("machine_id", "gt6modern:machine/fluid_tank/99999");
        assertUnchangedAfterLoad(restored, wrongMachine);

        CompoundTag futureSchema = saved.copy();
        futureSchema.getCompound("gt6modern_measuring_pot").putInt("schema_version", 2);
        assertUnchangedAfterLoad(restored, futureSchema);

        CompoundTag unknownFluid = saved.copy();
        unknownFluid.getCompound("gt6modern_measuring_pot").putString("fluid_id", "example:removed_fluid");
        assertUnchangedAfterLoad(restored, unknownFluid);

        CompoundTag emptyFluid = saved.copy();
        emptyFluid.getCompound("gt6modern_measuring_pot").putString("fluid_id", "minecraft:empty");
        assertUnchangedAfterLoad(restored, emptyFluid);

        CompoundTag incomplete = saved.copy();
        incomplete.getCompound("gt6modern_measuring_pot").remove("amount_mb");
        assertUnchangedAfterLoad(restored, incomplete);

        CompoundTag overMax = saved.copy();
        overMax.getCompound("gt6modern_measuring_pot").putLong("amount_mb", 1_001);
        assertUnchangedAfterLoad(restored, overMax);
    }

    private static MeasuringPotBlockEntity pot() {
        MeasuringPotBlock block = (MeasuringPotBlock) Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(MeasuringPotBlock.class::isInstance)
            .findFirst().orElseThrow();
        return new MeasuringPotBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static void assertUnchangedAfterLoad(MeasuringPotBlockEntity pot, CompoundTag tag) {
        pot.loadAdditional(tag, null);
        assertEquals(100, pot.state().limitMb());
        assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).is(Fluids.LAVA));
        assertEquals(800, pot.fluidHandler(Direction.UP).getFluidInTank(0).getAmount());
    }
}
