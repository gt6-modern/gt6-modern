// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.ThermosState;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class ThermosBlockEntityTest {
    private ThermosBlock block() {
        return (ThermosBlock) Gt6Blocks.machineBlocks().entrySet().stream()
            .filter(entry -> entry.getKey().getPath().endsWith("/32737"))
            .findFirst().orElseThrow().getValue().get();
    }

    private ThermosBlockEntity thermos() {
        ThermosBlock block = block();
        return new ThermosBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    @Test
    void topOnlyAndFunnelRollbackRequireTheExactCommittedDelta() {
        ThermosBlockEntity thermos = thermos();
        assertNull(thermos.fluidTapTarget(Direction.NORTH));
        IFluidHandler cachedTap = thermos.fluidTapTarget(Direction.UP);
        assertNotNull(cachedTap);
        FluidFunnelTransactionalTarget session = thermos.openFluidFunnelTarget(Direction.UP);
        assertNotNull(session);
        assertEquals(0, cachedTap.fill(water(1_000), IFluidHandler.FluidAction.EXECUTE));
        assertNull(thermos.openFluidFunnelTarget(Direction.UP));

        assertEquals(1_000, session.fill(water(1_000), false));
        assertTrue(session.removeExactly(water(500)).isEmpty());
        FluidStack componentDrift = water(1_000);
        componentDrift.set(DataComponents.CUSTOM_NAME, Component.literal("not opening payload"));
        assertTrue(session.removeExactly(componentDrift).isEmpty());
        assertEquals(1_000, session.removeExactly(water(1_000)).getAmount());
        assertTrue(thermos.state().contents().isEmpty());
        session.close();
        assertThrows(IllegalStateException.class, () -> session.fill(water(1_000), false));
    }

    @Test
    void loadInvalidatesCachedTapAndOpenFunnelSession() {
        ThermosBlockEntity thermos = thermos();
        IFluidHandler tap = thermos.fluidTapTarget(Direction.UP);
        assertNotNull(tap);
        thermos.loadFromItem(new ItemStack(block()));
        assertEquals(0, tap.fill(water(1_000), IFluidHandler.FluidAction.EXECUTE));

        FluidFunnelTransactionalTarget session = thermos.openFluidFunnelTarget(Direction.UP);
        assertNotNull(session);
        thermos.loadFromItem(new ItemStack(block()));
        assertThrows(IllegalStateException.class, () -> session.fill(water(1_000), false));
    }

    @Test
    void staleCloseCannotReleaseANewerFunnelSession() {
        ThermosBlockEntity thermos = thermos();
        FluidFunnelTransactionalTarget first = thermos.openFluidFunnelTarget(Direction.UP);
        assertNotNull(first);
        thermos.loadFromItem(new ItemStack(block()));
        FluidFunnelTransactionalTarget second = thermos.openFluidFunnelTarget(Direction.UP);
        assertNotNull(second);
        first.close();
        assertNull(thermos.fluidTapTarget(Direction.UP));
        assertNull(thermos.openFluidFunnelTarget(Direction.UP));
        second.close();
        assertNotNull(thermos.fluidTapTarget(Direction.UP));
    }

    @Test
    void portableHandlerIsSingularAndSimulationDoesNotMutate() {
        ItemStack item = new ItemStack(block());
        ThermosItemFluidHandler handler = new ThermosItemFluidHandler(item);
        assertEquals(1_000, handler.fill(water(1_000), IFluidHandler.FluidAction.SIMULATE));
        assertTrue(handler.getFluidInTank(0).isEmpty());
        assertEquals(1_000, handler.fill(water(1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, item.getCount());
        assertEquals(1_000, handler.getFluidInTank(0).getAmount());
        item.setCount(2);
        assertEquals(0, handler.fill(water(1_000), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(handler.drain(1_000, IFluidHandler.FluidAction.EXECUTE).isEmpty());
    }

    @Test
    void itemHandlersReloadBeforeWriteAndRejectMalformedMachineBoundPayloads() {
        ItemStack item = new ItemStack(block());
        ThermosItemFluidHandler stale = new ThermosItemFluidHandler(item);
        ThermosItemFluidHandler writer = new ThermosItemFluidHandler(item);
        FluidStack named = water(1_000);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("concurrent thermos"));
        assertEquals(1_000, writer.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, stale.fill(water(1_000), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(FluidStack.isSameFluidSameComponents(named, writer.getFluidInTank(0)));
        assertTrue(ThermosItemFluidHandler.isValidPlacementState(item));

        item.remove(DataComponents.MAX_STACK_SIZE);
        assertFalse(ThermosItemFluidHandler.isValidPlacementState(item));
        item.set(DataComponents.MAX_STACK_SIZE, 1);
        item.set(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get(), "gt6modern:wrong#1");
        assertFalse(ThermosItemFluidHandler.isValidPlacementState(item));
        item.set(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get(), ThermosItemFluidHandler.MACHINE_SCHEMA);
        item.set(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), net.neoforged.neoforge.fluids.SimpleFluidContent.EMPTY);
        assertFalse(ThermosItemFluidHandler.isValidPlacementState(item));
    }

    @Test
    void emptyThermosRequiresTheExactPortableStackLimit() {
        ItemStack empty = new ItemStack(block());
        assertTrue(ThermosItemFluidHandler.isValidPlacementState(empty));
        empty.set(DataComponents.MAX_STACK_SIZE, 1);
        assertFalse(ThermosItemFluidHandler.isValidPlacementState(empty));
        empty.set(DataComponents.MAX_STACK_SIZE, 64);
        assertFalse(ThermosItemFluidHandler.isValidPlacementState(empty));
    }

    @Test
    void registeredFluidPolicyAcceptsMagicButRejectsGasAcidPlasmaAndPower() {
        ThermosFluidTank vanillaWater = new ThermosFluidTank(new ThermosState(), () -> { });
        assertEquals(1_000, vanillaWater.fill(water(1_000), IFluidHandler.FluidAction.SIMULATE));
        assertAccepted("gt6modern:molten_wax_magic");
        assertRejected("gt6modern:nitrogen");
        assertRejected("gt6modern:sulfuric_acid");
        assertRejected("gt6modern:heliumplasma");
        assertRejected("gt6modern:hotheavywater");
    }

    private static void assertAccepted(String id) {
        ThermosFluidTank tank = new ThermosFluidTank(new ThermosState(), () -> { });
        assertEquals(1_000, tank.fill(registered(id), IFluidHandler.FluidAction.SIMULATE), id);
    }

    private static void assertRejected(String id) {
        ThermosFluidTank tank = new ThermosFluidTank(new ThermosState(), () -> { });
        assertEquals(0, tank.fill(registered(id), IFluidHandler.FluidAction.SIMULATE), id);
    }

    private static FluidStack registered(String id) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), 1_000);
    }

    private static FluidStack water(int amount) { return new FluidStack(Fluids.WATER, amount); }
}
