// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MeasuringPotBlockEntityTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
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
        original.saveAdditional(saved, REGISTRIES);

        MeasuringPotBlockEntity restored = pot();
        restored.loadAdditional(saved, REGISTRIES);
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

    @Test
    void tapSourceIsHorizontalExclusiveAndRestoresBeforeReleasingCapability() {
        MeasuringPotBlockEntity pot = pot();
        IFluidHandler top = pot.fluidHandler(Direction.UP);
        assertEquals(1_000, top.fill(
            new FluidStack(Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE
        ));
        assertNull(pot.openFluidTapSource(Direction.UP));

        try (FluidTapTransactionalSource source = pot.openFluidTapSource(Direction.EAST)) {
            assertNotNull(source);
            assertNull(pot.openFluidTapSource(Direction.WEST));
            assertEquals(0, top.fill(
                new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.SIMULATE
            ));
            assertTrue(top.drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty());
            FluidStack drained = source.drain(400, IFluidHandler.FluidAction.EXECUTE);
            assertEquals(400, drained.getAmount());
            source.restoreExactly(drained);
        }

        assertEquals(1_000, top.drain(1_000, IFluidHandler.FluidAction.SIMULATE).getAmount());
        try (FluidTapTransactionalSource reopened = pot.openFluidTapSource(Direction.WEST)) {
            assertNotNull(reopened);
        }
    }

    @Test
    void tapRollbackRestoresOverLimitOpeningSnapshotAfterShortOrThrowingTarget() {
        for (boolean throwsOnExecute : new boolean[] {false, true}) {
            MeasuringPotBlockEntity pot = pot();
            IFluidHandler top = pot.fluidHandler(Direction.UP);
            assertEquals(1_000, top.fill(
                new FluidStack(Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE
            ));
            pot.state().setLimit(100);

            try (FluidTapTransactionalSource source = pot.openFluidTapSource(Direction.EAST)) {
                assertNotNull(source);
                IFluidHandler target = new ExecuteFailureTarget(throwsOnExecute);
                if (throwsOnExecute) {
                    assertThrows(IllegalStateException.class, () -> FluidTapBlock.transferToTopOpen(
                        org.gt6modern.core.machine.FluidTapDefinition.forLegacyId(32728), source, target
                    ));
                } else {
                    assertEquals(0, FluidTapBlock.transferToTopOpen(
                        org.gt6modern.core.machine.FluidTapDefinition.forLegacyId(32728), source, target
                    ));
                }
            }

            assertEquals(100, pot.state().limitMb());
            assertEquals(1_000, top.getFluidInTank(0).getAmount());
            assertTrue(top.getFluidInTank(0).is(Fluids.WATER));
        }
    }

    @Test
    void funnelTargetIsTopExclusiveAndRestoresItsOpeningSnapshotExactly() {
        MeasuringPotBlockEntity pot = pot();
        assertNull(pot.openFluidFunnelTarget(Direction.NORTH));
        FluidFunnelTransactionalTarget target = pot.openFluidFunnelTarget(Direction.UP);
        assertNotNull(target);
        assertNull(pot.openFluidFunnelTarget(Direction.UP));
        assertNull(pot.openFluidTapSource(Direction.EAST));
        assertEquals(400, target.fill(new FluidStack(Fluids.WATER, 400), true));
        assertEquals(400, target.fill(new FluidStack(Fluids.WATER, 400), false));
        assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).is(Fluids.WATER));
        assertEquals(400, pot.fluidHandler(Direction.UP).getFluidInTank(0).getAmount());

        FluidStack removed = target.removeExactly(new FluidStack(Fluids.WATER, 400));
        assertTrue(removed.is(Fluids.WATER));
        assertEquals(400, removed.getAmount());
        assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty());
        target.close();
        assertThrows(IllegalStateException.class, () ->
            target.fill(new FluidStack(Fluids.WATER, 1), true)
        );
        try (FluidFunnelTransactionalTarget reopened = pot.openFluidFunnelTarget(Direction.UP)) {
            assertNotNull(reopened);
        }
    }

    @Test
    void funnelRollbackRestoresANonEmptyOpeningSnapshotExactly() {
        MeasuringPotBlockEntity pot = pot();
        IFluidHandler top = pot.fluidHandler(Direction.UP);
        assertEquals(250, top.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE));
        try (FluidFunnelTransactionalTarget target = pot.openFluidFunnelTarget(Direction.UP)) {
            assertEquals(400, target.fill(new FluidStack(Fluids.WATER, 400), false));
            assertEquals(400, target.removeExactly(new FluidStack(Fluids.WATER, 400)).getAmount());
        }
        assertTrue(top.getFluidInTank(0).is(Fluids.WATER));
        assertEquals(250, top.getFluidInTank(0).getAmount());
    }

    @Test
    void funnelPreservesComponentBearingFluidThroughExactInsertionAndRollback() {
        MeasuringPotBlockEntity pot = pot();
        FluidStack namedWater = new FluidStack(Fluids.WATER, 400);
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("must not be discarded"));
        try (FluidFunnelTransactionalTarget target = pot.openFluidFunnelTarget(Direction.UP)) {
            assertEquals(400, target.fill(namedWater, true));
            assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty());
            assertEquals(400, target.fill(namedWater, false));
            FluidStack stored = pot.fluidHandler(Direction.UP).getFluidInTank(0);
            assertEquals(400, stored.getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(namedWater, stored));
            FluidStack rolledBack = target.removeExactly(namedWater);
            assertEquals(400, rolledBack.getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(namedWater, rolledBack));
        }
        assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty());
    }

    private static final class ExecuteFailureTarget implements IFluidHandler {
        private final boolean throwsOnExecute;

        private ExecuteFailureTarget(boolean throwsOnExecute) {
            this.throwsOnExecute = throwsOnExecute;
        }

        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 1_000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (action == FluidAction.SIMULATE) return stack.getAmount();
            if (throwsOnExecute) throw new IllegalStateException("synthetic target failure");
            return 0;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maximum, FluidAction action) { return FluidStack.EMPTY; }
    }

    private static MeasuringPotBlockEntity pot() {
        MeasuringPotBlock block = (MeasuringPotBlock) Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(MeasuringPotBlock.class::isInstance)
            .findFirst().orElseThrow();
        return new MeasuringPotBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static void assertUnchangedAfterLoad(MeasuringPotBlockEntity pot, CompoundTag tag) {
        pot.loadAdditional(tag, REGISTRIES);
        assertEquals(100, pot.state().limitMb());
        assertTrue(pot.fluidHandler(Direction.UP).getFluidInTank(0).is(Fluids.LAVA));
        assertEquals(800, pot.fluidHandler(Direction.UP).getFluidInTank(0).getAmount());
    }
}
