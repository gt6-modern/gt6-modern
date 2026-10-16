// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

/** Authored source-only owned channel tests; execution is NOT_RUN in this source window. */
class DrainCoverOwnedTargetTest {
    private static FluidStack water(String name, int amount) {
        var stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    private static CatalogFluidPipeRuntime pipe() {
        return new CatalogFluidPipeRuntime(CompleteTransportCatalog.loadDefault().byLegacyId(26125).orElseThrow(),
            new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}), () -> {}, () -> false);
    }
    private static int[] masks(CatalogFluidPipeRuntime runtime) throws Exception {
        var field = CatalogFluidPipeRuntime.class.getDeclaredField("receivedFrom");
        field.setAccessible(true);
        return ((int[]) field.get(runtime)).clone();
    }
    @Test void exactCreditRollbackPreservesLongQuantityAndComponentsAfterOwnerLoss() {
        long capacity = 2L * Integer.MAX_VALUE + 1000;
        var tank = new ComponentFluidPipeTank(capacity, () -> {}, s -> true);
        tank.fill(water("old", Integer.MAX_VALUE), FluidAction.EXECUTE);
        tank.fill(water("old", Integer.MAX_VALUE), FluidAction.EXECUTE);
        var owner = new AtomicBoolean(true);
        try (var credit = tank.openCredit(owner::get)) {
            assertEquals(1000, credit.fill(water("old", 1000), true));
            assertEquals(capacity - 1000, tank.storedAmount(), "pending credit is not visible inventory");
            owner.set(false);
            assertFalse(credit.commit());
        }
        assertEquals(capacity - 1000, tank.storedAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water("old", 1), tank.getFluidInTank(0)));
    }
    @Test void fullRequirementRefusesCapacityMinusOneWhilePartialAndCommitRemainExact() {
        var tank = new ComponentFluidPipeTank(999, () -> {}, s -> true);
        try (var credit = tank.openCredit(() -> true)) {
            assertEquals(0, credit.fill(water("source", 1000), true));
        }
        assertEquals(0, tank.storedAmount());
        try (var credit = tank.openCredit(() -> true)) {
            assertEquals(999, credit.fill(water("source", 16000), false));
            assertTrue(credit.commit());
        }
        assertEquals(999, tank.storedAmount());
    }
    @Test void creditDebitAndOrdinaryExecuteAreMutuallyExclusive() {
        var tank = new ComponentFluidPipeTank(1000, () -> {}, s -> true);
        tank.fill(water("original", 20), FluidAction.EXECUTE);
        try (var credit = tank.openCredit(() -> true)) {
            assertThrows(IllegalStateException.class, tank::openTransfer);
            assertThrows(IllegalStateException.class, () -> tank.openCredit(() -> true));
            assertEquals(10, credit.fill(water("original", 10), true));
            assertEquals(0, tank.fill(water("original", 1), FluidAction.EXECUTE));
            assertTrue(tank.drain(30, FluidAction.EXECUTE).isEmpty());
        }
        assertEquals(20, tank.storedAmount());
        try (var debit = tank.openTransfer()) {
            assertThrows(IllegalStateException.class, () -> tank.openCredit(() -> true));
        }
    }
    @Test void pendingCloseAndCommitNeverCallOrdinaryNotificationAndCommitRechecksPolicy() {
        var policy = new AtomicBoolean(true);
        var changed = new java.util.concurrent.atomic.AtomicInteger();
        var tank = new ComponentFluidPipeTank(1000, changed::incrementAndGet, s -> policy.get());
        tank.fill(water("original", 42), FluidAction.EXECUTE);
        assertEquals(1, changed.get());
        try (var credit = tank.openCredit(() -> true)) {
            assertEquals(50, credit.fill(water("original", 50), true));
            assertEquals(42, tank.storedAmount()); assertEquals(1, changed.get());
            policy.set(false);
            assertFalse(credit.commit());
        }
        assertEquals(42, tank.storedAmount()); assertEquals(1, changed.get());
        policy.set(true);
        try (var credit = tank.openCredit(() -> true)) {
            assertEquals(50, credit.fill(water("original", 50), true));
            assertTrue(credit.commit());
        }
        assertEquals(92, tank.storedAmount()); assertEquals(1, changed.get());
        assertTrue(FluidStack.isSameFluidSameComponents(water("original", 1), tank.getFluidInTank(0)));
    }
    @Test void firstOpaqueCaptureDuringPendingCreditSavesOnlyCommittedProjection() {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
            net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        var tank = new ComponentFluidPipeTank(2000, () -> { fail("credit must not notify"); }, s -> true);
        var current = new AtomicBoolean(true);
        net.minecraft.nbt.CompoundTag opaque;
        try (var credit = tank.openCredit(current::get)) {
            assertEquals(1000, credit.fill(water("pending", 1000), true));
            var before = new net.minecraft.nbt.CompoundTag(); before.put("gt6modern_pipe", tank.save(registries));
            var partial = new net.minecraft.nbt.CompoundTag(); var pipe = new net.minecraft.nbt.CompoundTag();
            pipe.putString("pressure_valve_disconnect", "future opaque state"); partial.put("gt6modern_pipe", pipe);
            opaque = PressureValveTankSource.retainPartial(before, partial, "gt6modern_pipe");
            current.set(false); assertFalse(credit.commit());
            assertEquals(0, opaque.getCompound("gt6modern_pipe").getLong("amount_mb"));
            assertFalse(opaque.getCompound("gt6modern_pipe").contains("contents"));
        }
        assertEquals(0, tank.storedAmount());
        // Restoring the committed projection cannot resurrect the credit alongside an untouched source.
        var recovered = new ComponentFluidPipeTank(2000, () -> {}, s -> true);
        var projection = opaque.getCompound("gt6modern_pipe").copy(); projection.remove("pressure_valve_disconnect");
        recovered.load(projection, registries); assertEquals(0, recovered.storedAmount());
    }
    @Test void wrongComponentsAreRejectedAndEmptyOriginalRemainsEmptyAfterRollback() {
        var tank = new ComponentFluidPipeTank(1000, () -> {}, s -> true);
        try (var credit = tank.openCredit(() -> true)) { assertEquals(10, credit.fill(water("new", 10), true)); }
        assertTrue(tank.getFluidInTank(0).isEmpty());
        tank.fill(water("old", 20), FluidAction.EXECUTE);
        try (var credit = tank.openCredit(() -> true)) { assertEquals(0, credit.fill(water("new", 10), true)); }
        assertEquals(20, tank.storedAmount());
    }
    @Test void catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask() throws Exception {
        var pipe = pipe();
        pipe.fluidHandler(Direction.NORTH).fill(water("a", 200), FluidAction.EXECUTE);
        pipe.fluidHandler(Direction.WEST).fill(water("b", 300), FluidAction.EXECUTE);
        int[] before = masks(pipe);
        var current = new AtomicBoolean(true);
        try (var credit = pipe.drainTarget(Direction.EAST, current::get, () -> {})) {
            assertEquals(100, credit.fill(water("b", 100), true));
            assertEquals(300, pipe.storedAmount(1), "pending credit cannot enter an opaque snapshot");
            current.set(false);
            assertFalse(credit.commit());
        }
        assertEquals(200, pipe.storedAmount(0)); assertEquals(300, pipe.storedAmount(1));
        assertTrue(pipe.channel(2).getFluidInTank(0).isEmpty());
        assertArrayEquals(before, masks(pipe));
        assertTrue(FluidStack.isSameFluidSameComponents(water("b", 1), pipe.channel(1).getFluidInTank(0)));
    }
    @Test void anyIsOneOwnedPathAndDoesNotInventAReceivedDirection() throws Exception {
        var pipe = pipe();
        try (var credit = pipe.drainTarget(null, () -> true, () -> {})) {
            assertEquals(900, credit.fill(water("a", 16000), false)); assertTrue(credit.commit());
        }
        assertArrayEquals(new int[4], masks(pipe));
        try (var credit = pipe.drainTarget(Direction.SOUTH, () -> true, () -> {})) {
            assertEquals(0, credit.fill(water("a", 1), false));
        }
        assertEquals(900, pipe.storedAmount(0));
        assertTrue(pipe.channel(1).getFluidInTank(0).isEmpty(), "Never spill same identity into another channel");
        try (var credit = pipe.drainTarget(Direction.SOUTH, () -> true, () -> {})) {
            assertEquals(100, credit.fill(water("b", 100), true)); assertTrue(credit.commit());
        }
        assertEquals(1 << Direction.SOUTH.get3DDataValue(), masks(pipe)[1]);
    }
}
