// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BronzeDrumBlockEntityTest {
    @Test void exposesOneSharedTankOnSixFacesAndUnsidedAccess() {
        BronzeDrumBlockEntity drum = drum();
        IFluidHandler first = drum.fluidHandler(null);
        assertNotNull(first);
        for (Direction direction : Direction.values()) assertSame(first, drum.fluidHandler(direction));
        assertEquals(64_000, first.getTankCapacity(0));
    }

    @Test void strictMachineBoundNbtCannotOverwriteLiveState() {
        BronzeDrumBlockEntity drum = drum();
        assertEquals(1_000, drum.fluidHandler(Direction.NORTH).fill(
            fluid("nitrogen", 1_000), IFluidHandler.FluidAction.EXECUTE
        ));
        CompoundTag saved = new CompoundTag();
        drum.saveAdditional(saved, registries());

        CompoundTag wrongMachine = saved.copy();
        wrongMachine.getCompound("gt6modern_bronze_drum")
            .putString("machine_id", "gt6modern:machine/fluid_tank/32740");
        drum.loadAdditional(wrongMachine, registries());
        CompoundTag wrongType = saved.copy();
        wrongType.getCompound("gt6modern_bronze_drum").putString("schema_version", "one");
        drum.loadAdditional(wrongType, registries());
        CompoundTag missing = saved.copy();
        missing.getCompound("gt6modern_bronze_drum").remove("contents");
        drum.loadAdditional(missing, registries());

        assertEquals(1_000, drum.fluidHandler(Direction.SOUTH).getFluidInTank(0).getAmount());
        assertTrue(drum.fluidHandler(Direction.SOUTH).getFluidInTank(0).is(
            Gt6Fluids.source(FluidId.parse("gt6modern:nitrogen")).get()
        ));
    }

    @Test void transactionalOpeningSnapshotRollsBackOnlyBeforeCommitAndIsIdempotent() {
        BronzeDrumBlockEntity drum = drum();
        IFluidHandler tank = drum.fluidHandler(Direction.UP);
        assertEquals(1_000, tank.fill(fluid("nitrogen", 1_000), IFluidHandler.FluidAction.EXECUTE));
        FluidCapNozzleTransactionalTarget uncommitted = drum.openFluidCapNozzleTarget(Direction.NORTH);
        assertEquals(500, uncommitted.capnozzleFill(fluid("nitrogen", 500), false));
        uncommitted.rollbackExactly();
        uncommitted.rollbackExactly();
        assertEquals(1_000, tank.getFluidInTank(0).getAmount());
        uncommitted.close();

        FluidCapNozzleTransactionalTarget committed = drum.openFluidCapNozzleTarget(Direction.SOUTH);
        assertEquals(500, committed.capnozzleFill(fluid("nitrogen", 500), false));
        committed.commit();
        committed.close();
        committed.close();
        assertEquals(1_500, tank.getFluidInTank(0).getAmount());
    }

    private static BronzeDrumBlockEntity drum() {
        var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.legacyId() == 32102).findFirst().orElseThrow();
        var block = (BronzeDrumBlock) Gt6Blocks.machineBlocks().get(
            ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())
        ).get();
        return new BronzeDrumBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static FluidStack fluid(String path, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), amount);
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
