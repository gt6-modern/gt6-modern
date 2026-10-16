// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.control;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AdvancedButtonStateTest {
    @Test void defaultPressExpiresOnlyAfterTwentyFirstTick() {
        var s = new AdvancedButtonState(); assertTrue(s.activate(false));
        for (int i = 0; i < 20; i++) { assertFalse(s.tick(false, false).playReleaseSound()); assertEquals(15, s.weakSignal()); }
        assertTrue(s.tick(false, false).playReleaseSound()); assertEquals(0, s.weakSignal());
        assertFalse(s.tick(false, false).changed());
    }
    @Test void repeatedPressRestartsCountdownAndRemoteSuppressesSound() {
        var s = new AdvancedButtonState(); s.activate(false); s.tick(false, false); s.activate(true);
        assertEquals(20, s.snapshot().remaining());
        for (int i = 0; i < 21; i++) assertFalse(s.tick(false, false).playReleaseSound());
        assertEquals(0, s.weakSignal());
    }
    @Test void latchingModeDoesNotCountDown() {
        var s = new AdvancedButtonState(); s.monkeyWrench(false); s.activate(false);
        assertFalse(s.tick(false, false).changed()); assertEquals(15, s.weakSignal());
        s.activate(false); assertEquals(0, s.weakSignal());
    }
    @Test void lampOnlySamplesNeighborChangesAndNeverEmits() {
        var s = new AdvancedButtonState(); s.monkeyWrench(true);
        assertFalse(s.activate(false)); assertFalse(s.activate(true));
        assertFalse(s.tick(false, true).changed()); assertFalse(s.glowing());
        assertTrue(s.tick(true, true).changed()); assertTrue(s.glowing());
        assertEquals(0, s.weakSignal()); assertEquals(0, s.strongSignal(true));
        assertTrue(s.tick(true, false).changed());
    }
    @Test void inversionChangesActiveAndGlowIsIndependent() {
        var s = new AdvancedButtonState(); s.softHammer(false); assertEquals(15, s.weakSignal());
        s.activate(false); assertEquals(0, s.weakSignal());
        s.softHammer(true); assertTrue(s.glowing());
        for (int i = 0; i < 21; i++) s.tick(false, false);
        assertEquals(15, s.weakSignal()); assertFalse(s.glowing());
    }
    @Test void strengthWrapsAndStrongOutputIsFacingOnly() {
        var s = new AdvancedButtonState(); s.cutter(false); s.activate(false);
        assertEquals(1, s.strongSignal(true)); assertEquals(0, s.strongSignal(false));
        s.cutter(true); assertEquals(15, s.weakSignal());
    }
    @Test void worldRestoreKeepsTimerButDoesNotReplayReleaseSound() {
        var s = new AdvancedButtonState(); s.activate(false);
        for (int i = 0; i < 7; i++) s.tick(false, false);
        var restored = AdvancedButtonState.restore(s.snapshot()); assertEquals(s.snapshot(), restored.snapshot());
        for (int i = 0; i < 14; i++) assertFalse(restored.tick(false, false).playReleaseSound());
        assertEquals(0, restored.weakSignal());
        assertEquals(0, s.itemSnapshot().remaining()); assertFalse(s.itemSnapshot().active());
    }
    @Test void toolModeSequenceAndDurationAreSourceBased() {
        var s = new AdvancedButtonState(); s.screwdriver(true); s.screwdriver(false);
        assertEquals(41, s.snapshot().duration()); s.monkeyWrench(true); assertTrue(s.lampMode());
        s.monkeyWrench(false); assertFalse(s.lampMode()); assertEquals(0, s.snapshot().duration());
        s.monkeyWrench(false); assertEquals(1, s.snapshot().duration());
        s.monkeyWrench(false); s.monkeyWrench(true); assertEquals(20, s.snapshot().duration());
    }
    @Test void toolSwitchBackToTimedModePreservesNegativeCountdown() {
        var s = new AdvancedButtonState(); s.activate(false);
        for (int i = 0; i < 21; i++) s.tick(false, false);
        s.monkeyWrench(false); s.activate(false); s.monkeyWrench(false); s.tick(false, false);
        assertEquals(-2, s.snapshot().remaining());
        assertEquals(s.snapshot(), AdvancedButtonState.restore(s.snapshot()).snapshot());
    }
    @Test void designFamiliesWrapAndResetIndex() {
        var s = new AdvancedButtonState(); s.chisel(true);
        for (int i = 0; i < 10; i++) s.chisel(false);
        assertEquals(0, s.snapshot().designIndex());
        for (int i = 0; i < 6; i++) s.chisel(true);
        assertEquals(0, s.snapshot().designType());
    }
}
