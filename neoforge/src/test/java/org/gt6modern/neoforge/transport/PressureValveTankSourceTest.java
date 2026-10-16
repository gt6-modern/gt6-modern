// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.junit.jupiter.api.Test;

class PressureValveTankSourceTest {
    private static FluidStack water(int amount) {
        var fluid = new FluidStack(Fluids.WATER, amount);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("Valve original component"));
        return fluid;
    }
    @Test void exactLongFullnessTypedDebitAndOriginalRollback() {
        long capacity = 2L * Integer.MAX_VALUE + 17;
        var tank = new ComponentFluidPipeTank(capacity, () -> {}, f -> true);
        tank.fill(water(Integer.MAX_VALUE), FluidAction.EXECUTE);
        tank.fill(water(Integer.MAX_VALUE), FluidAction.EXECUTE);
        tank.fill(water(16), FluidAction.EXECUTE);
        var current = new AtomicBoolean(true);
        try (var source = new PressureValveTankSource(tank, current::get)) {
            assertEquals(Integer.MAX_VALUE, source.getFluidInTank(0).getAmount());
            assertEquals(capacity - 1, source.storedAmount());
            assertEquals(capacity, source.capacity());
            assertThrows(IllegalStateException.class, () -> source.drain(1, FluidAction.EXECUTE));
            var drained = source.drain(water(91), FluidAction.EXECUTE);
            assertEquals(91, drained.getAmount());
            assertEquals(0, tank.fill(water(100), FluidAction.EXECUTE), "original exclusive session");
            current.set(false);
            assertTrue(source.drain(water(1), FluidAction.EXECUTE).isEmpty());
            source.restoreExactly(drained); // Original-channel restoration survives stale-owner transition.
            assertEquals(capacity - 1, tank.storedAmount());
            assertThrows(IllegalStateException.class, () -> source.restoreExactly(drained));
        }
        assertEquals(1, tank.fill(water(1), FluidAction.EXECUTE));
        try (var source = new PressureValveTankSource(tank, () -> true)) {
            assertEquals(capacity, source.storedAmount());
        }
    }
    @Test void wrongComponentsCannotDebitOrRestoreAndSessionIsExclusive() {
        var tank = new ComponentFluidPipeTank(100, () -> {}, f -> true);
        tank.fill(water(100), FluidAction.EXECUTE);
        try (var source = new PressureValveTankSource(tank, () -> true)) {
            assertThrows(IllegalStateException.class, () -> new PressureValveTankSource(tank, () -> true));
            assertTrue(source.drain(new FluidStack(Fluids.WATER, 10), FluidAction.EXECUTE).isEmpty());
            var drained = source.drain(water(10), FluidAction.EXECUTE);
            assertThrows(IllegalStateException.class, () -> source.restoreExactly(new FluidStack(Fluids.WATER, 10)));
            source.restoreExactly(drained);
            assertEquals(100, source.storedAmount());
        }
    }
    @Test void unknownMaskFieldsRoundTripAndValidCompleteRecoveryIsExplicit() {
        for (var malformed : java.util.List.of(StringTag.valueOf("future"), IntTag.valueOf(4),
                future(2, 3, false), future(1, 64, false), future(1, 3, true))) {
            var state = new PressureValveTankSource.DisconnectState();
            state.set(Direction.EAST, true);
            CompoundTag complete = new CompoundTag(); complete.put(PressureValveTankSource.DisconnectState.KEY, malformed.copy());
            state.loadComplete(complete);
            assertFalse(state.readable());
            assertFalse(state.set(Direction.EAST, false));
            CompoundTag saved = new CompoundTag(); state.save(saved);
            assertEquals(malformed, saved.get(PressureValveTankSource.DisconnectState.KEY));
            var fresh = new PressureValveTankSource.DisconnectState(); fresh.loadComplete(saved);
            CompoundTag again = new CompoundTag(); fresh.save(again);
            assertEquals(saved, again);
            state.loadComplete(new CompoundTag()); // Explicit COMPLETE old pipe payload means default zero.
            assertTrue(state.readable()); assertFalse(state.disconnected(Direction.EAST));
        }
    }
    private static CompoundTag future(int schema, int mask, boolean extra) {
        var tag = new CompoundTag(); tag.putInt("schema_version", schema); tag.putInt("mask", mask);
        if (extra) tag.putString("future", "preserve"); return tag;
    }
    @Test void eachSideMaskPersistsIndependentlyIncludingRemovedCoverHistory() {
        var state = new PressureValveTankSource.DisconnectState();
        for (Direction face : Direction.values()) {
            assertTrue(state.set(face, true)); assertFalse(state.set(face, true));
            var tag = new CompoundTag(); state.save(tag);
            var restored = new PressureValveTankSource.DisconnectState(); restored.loadComplete(tag);
            assertTrue(restored.disconnected(face)); assertTrue(restored.set(face, false));
            assertFalse(restored.disconnected(face));
        }
    }
    @Test void missingMaskIsDifferentFromPresentEmptyOrWrongTypedMask() {
        String pipeKey = "gt6modern_fluid_pipe";
        var owner = new CompoundTag(); var pipe = new CompoundTag(); owner.put(pipeKey, pipe);
        assertFalse(PressureValveTankSource.malformedMask(owner, pipeKey));
        pipe.put(PressureValveTankSource.DisconnectState.KEY, new CompoundTag());
        assertTrue(PressureValveTankSource.malformedMask(owner, pipeKey));
        pipe.put(PressureValveTankSource.DisconnectState.KEY, StringTag.valueOf("future encoding"));
        assertTrue(PressureValveTankSource.malformedMask(owner, pipeKey));
        pipe.put(PressureValveTankSource.DisconnectState.KEY, future(1, 0, false));
        assertFalse(PressureValveTankSource.malformedMask(owner, pipeKey));
    }
    @Test void opaqueRecoveryRejectsNonfaithfulOtherFieldsInsteadOfOnlyValidatingTheMask() {
        String pipeKey = "gt6modern_fluid_pipe";
        var incoming = new CompoundTag(); var pipe = new CompoundTag(); pipe.putLong("amount_mb", 17);
        incoming.put(pipeKey, pipe); incoming.put("gt6modern_attachments", new CompoundTag());
        var normalized = incoming.copy();
        normalized.getCompound(pipeKey).put(PressureValveTankSource.DisconnectState.KEY, future(1, 0, false));
        assertDoesNotThrow(() -> PressureValveTankSource.validateRecoveryRoundTrip(incoming, normalized, pipeKey, false));
        var changedFluid = normalized.copy(); changedFluid.getCompound(pipeKey).putLong("amount_mb", 3);
        assertThrows(IllegalArgumentException.class,
            () -> PressureValveTankSource.validateRecoveryRoundTrip(incoming, changedFluid, pipeKey, false));
        var changedCovers = normalized.copy(); changedCovers.getCompound("gt6modern_attachments").putInt("schema_version", 999);
        assertThrows(IllegalArgumentException.class,
            () -> PressureValveTankSource.validateRecoveryRoundTrip(incoming, changedCovers, pipeKey, false));
        var lostEngine = incoming.copy(); var persistent = new CompoundTag(); persistent.putString("keep", "original");
        lostEngine.put("NeoForgeData", persistent);
        assertThrows(IllegalArgumentException.class,
            () -> PressureValveTankSource.validateRecoveryRoundTrip(lostEngine, normalized, pipeKey, false));
    }
    @Test void initialPartialOpaqueMaskKeepsCompletePipeAndExactIncomingFields() {
        String pipeKey = "gt6modern_fluid_pipe";
        var current = new CompoundTag(); var pipe = new CompoundTag();
        var tank = new CompoundTag(); tank.putLong("amount_mb", 17);
        var components = new CompoundTag(); components.putString("name", "original identity");
        tank.put("components", components); pipe.put("tank", tank);
        pipe.put(PressureValveTankSource.DisconnectState.KEY, future(1, 3, false));
        pipe.put("future_pipe", components.copy()); // Incoming unknown compound replaces this whole field.
        current.put(pipeKey, pipe); current.put("paid_covers", components.copy());
        var incoming = new CompoundTag(); var partial = new CompoundTag();
        var raw = new CompoundTag(); raw.putString("future_encoding", "opaque");
        partial.put(PressureValveTankSource.DisconnectState.KEY, raw);
        var unknown = new CompoundTag(); unknown.putInt("unknown", 4); partial.put("future_pipe", unknown);
        incoming.put(pipeKey, partial); incoming.putString("future_owner", "exact");
        var retained = PressureValveTankSource.retainPartial(current, incoming, pipeKey);
        assertEquals(tank, retained.getCompound(pipeKey).get("tank"));
        assertEquals(raw, retained.getCompound(pipeKey).get(PressureValveTankSource.DisconnectState.KEY));
        assertEquals(unknown, retained.getCompound(pipeKey).get("future_pipe"));
        assertEquals(current.get("paid_covers"), retained.get("paid_covers"));
        assertEquals(incoming.get("future_owner"), retained.get("future_owner"));
        assertFalse(current.contains("future_owner"));
        assertFalse(partial.contains("tank"));
    }
    @Test void recoveryProbeRejectsHeldSessionWithoutAffectingItsOriginalRollback() {
        var changes = new java.util.concurrent.atomic.AtomicInteger();
        var tank = new ComponentFluidPipeTank(100, changes::incrementAndGet, f -> true);
        tank.fill(water(17), FluidAction.EXECUTE);
        int before = changes.get();
        PressureValveTankSource.requireRecoveryIdle(tank);
        assertEquals(before, changes.get()); assertEquals(17, tank.storedAmount());
        try (var source = new PressureValveTankSource(tank, () -> true)) {
            var debit = source.drain(water(3), FluidAction.EXECUTE);
            int afterDebit = changes.get();
            assertThrows(IllegalStateException.class, () -> PressureValveTankSource.requireRecoveryIdle(tank));
            assertEquals(afterDebit, changes.get()); assertEquals(14, tank.storedAmount());
            source.restoreExactly(debit);
            assertEquals(17, tank.storedAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(water(17), tank.getFluidInTank(0)));
        }
        int afterRollback = changes.get();
        assertDoesNotThrow(() -> PressureValveTankSource.requireRecoveryIdle(tank));
        assertEquals(afterRollback, changes.get()); assertEquals(17, tank.storedAmount());
    }

}
