// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

    @Test void transactionIsExclusiveRejectsCapabilityMutationAndHasTerminalTargets() {
        BronzeDrumBlockEntity drum = drum();
        IFluidHandler tank = drum.fluidHandler(Direction.UP);
        assertEquals(1_000, tank.fill(fluid("nitrogen", 1_000), IFluidHandler.FluidAction.EXECUTE));
        FluidCapNozzleTransactionalTarget uncommitted = drum.openFluidCapNozzleTarget(Direction.NORTH);
        assertNull(drum.openFluidCapNozzleTarget(Direction.SOUTH), "nested sessions fail closed");
        assertEquals(0, tank.fill(fluid("nitrogen", 500), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(tank.drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(500, uncommitted.capnozzleFill(fluid("nitrogen", 500), false));
        uncommitted.rollbackExactly();
        uncommitted.rollbackExactly();
        assertEquals(0, uncommitted.capnozzleFill(fluid("nitrogen", 1), false));
        assertEquals(1_000, tank.getFluidInTank(0).getAmount());
        uncommitted.close();

        FluidCapNozzleTransactionalTarget committed = drum.openFluidCapNozzleTarget(Direction.SOUTH);
        assertEquals(500, committed.capnozzleFill(fluid("nitrogen", 500), false));
        committed.commit();
        committed.close();
        committed.close();
        assertEquals(0, committed.capnozzleFill(fluid("nitrogen", 1), false));
        assertEquals(1_500, tank.getFluidInTank(0).getAmount());

        FluidCapNozzleTransactionalTarget newer = drum.openFluidCapNozzleTarget(Direction.WEST);
        assertNotNull(newer);
        assertEquals(250, newer.capnozzleFill(fluid("nitrogen", 250), false));
        committed.rollbackExactly();
        newer.commit();
        assertEquals(1_750, tank.getFluidInTank(0).getAmount(), "old session cannot erase new commit");
    }

    @Test void componentBearingOpeningPreservesSimulationRollbackAndCommitPaths() {
        BronzeDrumBlockEntity drum = drum();
        IFluidHandler tank = drum.fluidHandler(Direction.DOWN);
        FluidStack opening = fluid("nitrogen", 1_000);
        opening.set(DataComponents.CUSTOM_NAME, Component.literal("opening component"));
        assertEquals(1_000, tank.fill(opening, IFluidHandler.FluidAction.EXECUTE));
        FluidCapNozzleTransactionalTarget simulated = drum.openFluidCapNozzleTarget(Direction.NORTH);
        assertEquals(500, simulated.capnozzleFill(opening.copyWithAmount(500), true));
        assertComponentAmount(tank, opening, 1_000);
        simulated.close();

        FluidCapNozzleTransactionalTarget rollback = drum.openFluidCapNozzleTarget(Direction.NORTH);
        assertEquals(500, rollback.capnozzleFill(opening.copyWithAmount(500), false));
        rollback.rollbackExactly();
        assertComponentAmount(tank, opening, 1_000);
        rollback.close();

        FluidCapNozzleTransactionalTarget committed = drum.openFluidCapNozzleTarget(Direction.NORTH);
        assertEquals(500, committed.capnozzleFill(opening.copyWithAmount(500), false));
        committed.commit();
        committed.close();
        assertComponentAmount(tank, opening, 1_500);
    }

    @Test void actualRegisteredNewDrumsBindTheirOwnPoliciesAndStrictTemperatures() {
        BronzeDrumBlockEntity invar = drum(32064), stainless = drum(32716);
        assertEquals(250, invar.fluidHandler(null).fill(fluid("molten_nickel", 250), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(250, stainless.fluidHandler(null).fill(fluid("molten_nickel", 250), IFluidHandler.FluidAction.EXECUTE));
        for (int id : java.util.List.of(32064, 32716)) {
            BronzeDrumBlockEntity drum = drum(id);
            IFluidHandler tank = drum.fluidHandler(null);
            assertEquals(1_000, tank.fill(fluid("nitrogen", 1_000), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, newTank(id).fill(fluid("steam", 1), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, newTank(id).fill(fluid("heliumplasma", 1), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, newTank(id).fill(fluid("cryotheum", 1), IFluidHandler.FluidAction.EXECUTE));
        }
        assertEquals(0, newTank(32064).fill(fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1_000, newTank(32716).fill(fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE));
    }

    @Test void newDrumsKeepMachineBoundNbtAndTerminalSessionsOnActualBlocks() {
        for (int id : java.util.List.of(32064, 32716)) {
            BronzeDrumBlockEntity drum = drum(id);
            IFluidHandler tank = drum.fluidHandler(null);
            FluidStack opening = fluid("nitrogen", 1_000);
            opening.set(DataComponents.CUSTOM_NAME, Component.literal("exact " + id));
            assertEquals(1_000, tank.fill(opening, IFluidHandler.FluidAction.EXECUTE));
            FluidCapNozzleTransactionalTarget session = drum.openFluidCapNozzleTarget(Direction.NORTH);
            assertNull(drum.openFluidCapNozzleTarget(Direction.SOUTH));
            assertEquals(500, session.capnozzleFill(opening.copyWithAmount(500), true));
            assertComponentAmount(tank, opening, 1_000);
            assertEquals(500, session.capnozzleFill(opening.copyWithAmount(500), false));
            assertEquals(0, session.capnozzleFill(fluid("molten_silicon", 1), false));
            FluidStack differentComponent = opening.copyWithAmount(1);
            differentComponent.set(DataComponents.CUSTOM_NAME, Component.literal("different"));
            assertEquals(0, session.capnozzleFill(differentComponent, false));
            session.rollbackExactly();
            assertComponentAmount(tank, opening, 1_000);
            FluidCapNozzleTransactionalTarget newer = drum.openFluidCapNozzleTarget(Direction.SOUTH);
            assertEquals(500, newer.capnozzleFill(opening.copyWithAmount(500), false));
            session.commit();
            newer.commit();
            assertComponentAmount(tank, opening, 1_500);
            BronzeDrumBlockEntity other = drum(id == 32064 ? 32716 : 32064);
            FluidStack otherFluid = fluid("nitrogen", 2_000);
            otherFluid.set(DataComponents.CUSTOM_NAME, Component.literal("other " + id));
            assertEquals(2_000, other.fluidHandler(null).fill(otherFluid, IFluidHandler.FluidAction.EXECUTE));
            CompoundTag wrong = new CompoundTag(); other.saveAdditional(wrong, registries());
            drum.loadAdditional(wrong, registries());
            assertComponentAmount(tank, opening, 1_500);
            for (CompoundTag malformed : malformedCopies(drum, id, opening)) {
                drum.loadAdditional(malformed, registries());
                assertComponentAmount(tank, opening, 1_500);
            }
        }
    }

    private static BronzeDrumBlockEntity drum() {
        return drum(32102);
    }
    private static BronzeDrumBlockEntity drum(int legacyId) {
        var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.legacyId() == legacyId).findFirst().orElseThrow();
        var block = (BronzeDrumBlock) Gt6Blocks.machineBlocks().get(
            ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())
        ).get();
        return new BronzeDrumBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    private static IFluidHandler newTank(int legacyId) { return drum(legacyId).fluidHandler(null); }
    private static java.util.List<CompoundTag> malformedCopies(BronzeDrumBlockEntity drum, int id, FluidStack expected) {
        CompoundTag saved = new CompoundTag(); drum.saveAdditional(saved, registries());
        java.util.List<CompoundTag> result = new java.util.ArrayList<>();
        CompoundTag future = saved.copy(); future.getCompound("gt6modern_bronze_drum").putInt("schema_version", 99); result.add(future);
        CompoundTag missing = saved.copy(); missing.getCompound("gt6modern_bronze_drum").remove("contents"); result.add(missing);
        CompoundTag wrongType = saved.copy(); wrongType.getCompound("gt6modern_bronze_drum").putString("contents", "bad"); result.add(wrongType);
        CompoundTag oversized = saved.copy(); oversized.getCompound("gt6modern_bronze_drum").put("contents", expected.copyWithAmount(64_001).saveOptional(registries())); result.add(oversized);
        CompoundTag policy = saved.copy(); policy.getCompound("gt6modern_bronze_drum").put("contents", fluid(id == 32064 ? "hydrochloric_acid" : "heliumplasma", 1).saveOptional(registries())); result.add(policy);
        return result;
    }

    private static FluidStack fluid(String path, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), amount);
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static void assertComponentAmount(IFluidHandler tank, FluidStack expected, int amount) {
        FluidStack actual = tank.getFluidInTank(0);
        assertEquals(amount, actual.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(expected, actual));
    }
}
