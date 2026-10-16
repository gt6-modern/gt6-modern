// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.Direction;
import org.gt6modern.core.machine.control.AdvancedButtonState;
import org.junit.jupiter.api.Test;

class AdvancedButtonCodecTest {
    @Test void allSixFacingsAndCountdownRoundTripExactly() {
        var state = new AdvancedButtonState(); state.softHammer(true); state.cutter(false);
        state.chisel(true); state.chisel(false); state.screwdriver(true); state.activate(false);
        state.tick(false, false);
        for (Direction direction : Direction.values()) {
            var restored = AdvancedButtonCodec.load(AdvancedButtonCodec.save(state.snapshot(), direction)).orElseThrow();
            assertEquals(direction, restored.facing()); assertEquals(state.snapshot(), restored.state().snapshot());
        }
    }
    @Test void malformedAndFutureStateAreRejectedWithoutChangingRawData() {
        var raw = AdvancedButtonCodec.save(new AdvancedButtonState().snapshot(), Direction.UP);
        raw.putInt("schema_version", 2); var copy = raw.copy();
        assertTrue(AdvancedButtonCodec.load(raw).isEmpty()); assertEquals(copy, raw);
        raw.putInt("schema_version", 1); raw.putInt("strength", 0);
        assertTrue(AdvancedButtonCodec.load(raw).isEmpty()); raw.putInt("strength", 15);
        raw.putString("facing", "sideways"); assertTrue(AdvancedButtonCodec.load(raw).isEmpty());
        raw.putString("facing", "up"); raw.remove("duration"); assertTrue(AdvancedButtonCodec.load(raw).isEmpty());
    }
    @Test void signedDurationOverflowAndNegativeCountdownRoundTrip() {
        var state = AdvancedButtonState.restore(new AdvancedButtonState.Snapshot(false, false, false,
            false, 15, -2, Long.MAX_VALUE, 0, 0));
        state.screwdriver(false); assertEquals(Long.MIN_VALUE, state.snapshot().duration());
        state.activate(false); assertEquals(-2, state.snapshot().remaining());
        var restored = AdvancedButtonCodec.load(AdvancedButtonCodec.save(state.snapshot(), Direction.NORTH)).orElseThrow();
        assertEquals(state.snapshot(), restored.state().snapshot());
    }
    @Test void unknownNestedFieldsAreRejectedWithoutChangingRawPayload() {
        var raw = AdvancedButtonCodec.save(new AdvancedButtonState().snapshot(), Direction.NORTH);
        raw.putString("unknown_paid_state", "preserve"); var original = raw.copy();
        assertTrue(AdvancedButtonCodec.load(raw).isEmpty()); assertEquals(original, raw);
    }
    @Test void itemStateExcludesActiveCountdown() {
        var state = new AdvancedButtonState(); state.activate(false);
        var decoded = AdvancedButtonCodec.load(AdvancedButtonCodec.save(state.itemSnapshot(), Direction.DOWN)).orElseThrow();
        assertFalse(decoded.state().snapshot().active()); assertEquals(0, decoded.state().snapshot().remaining());
        assertEquals(20, decoded.state().snapshot().duration());
    }
}
