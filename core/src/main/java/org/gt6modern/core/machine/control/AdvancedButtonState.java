// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.control;

/** Pure state semantics of pinned legacy MultiTileEntityButtonAdvanced (32711).
 * The platform owns authority, facing, sounds, persistence and neighbor updates.
 */
public final class AdvancedButtonState {
    private static final int[] DESIGNS = {1, 10, 26, 11, 8, 16, 22};
    private boolean active, inverted, glowInverted, lampMode, unclickSound;
    private int strength = 15, designType, designIndex;
    private long remaining, duration = 20;

    public record Snapshot(boolean active, boolean inverted, boolean glowInverted,
            boolean lampMode, int strength, long remaining, long duration,
            int designType, int designIndex) {
        public Snapshot {
            if (strength < 1 || strength > 15
                    || designType < 0 || designType >= DESIGNS.length
                    || designIndex < 0 || designIndex >= DESIGNS[designType]) {
                throw new IllegalArgumentException("Invalid advanced button state");
            }
        }
    }
    /** sound is transient, deliberately not persisted by legacy. */
    public record Tick(boolean changed, boolean playReleaseSound) {}

    public Snapshot snapshot() {
        return new Snapshot(active, inverted, glowInverted, lampMode, strength,
                remaining, duration, designType, designIndex);
    }
    public static AdvancedButtonState restore(Snapshot saved) {
        AdvancedButtonState result = new AdvancedButtonState();
        result.active = saved.active(); result.inverted = saved.inverted();
        result.glowInverted = saved.glowInverted(); result.lampMode = saved.lampMode();
        result.strength = saved.strength(); result.remaining = saved.remaining();
        result.duration = saved.duration(); result.designType = saved.designType();
        result.designIndex = saved.designIndex();
        return result;
    }
    /** Item drops retain settings, not the transient pressed state/countdown. */
    public Snapshot itemSnapshot() {
        return new Snapshot(false, inverted, glowInverted, lampMode, strength,
                0, duration, designType, designIndex);
    }
    public int weakSignal() { return active && !lampMode ? strength : 0; }
    public int strongSignal(boolean queryMatchesFacing) { return queryMatchesFacing ? weakSignal() : 0; }
    public boolean glowing() { return active != glowInverted; }
    public boolean lampMode() { return lampMode; }

    /** Repeated presses reset the full duration. Remote activation suppresses release sound. */
    public boolean activate(boolean remote) {
        if (lampMode) return false;
        if (duration > 0) { remaining = duration; active = !inverted; }
        else active = !active;
        unclickSound = !remote;
        return true;
    }
    /** Legacy releases at --remaining < 0, not at zero. Lamp sampling is update-driven. */
    public Tick tick(boolean neighborChanged, boolean incomingSignal) {
        if (lampMode) {
            if (!neighborChanged || active == incomingSignal) return new Tick(false, false);
            active = incomingSignal;
            return new Tick(true, false);
        }
        if (active != inverted && duration > 0) {
            if (--remaining < 0) {
                active = inverted;
                return new Tick(true, unclickSound);
            }
            return new Tick(true, false); // countdown must be marked dirty for restart fidelity
        }
        return new Tick(false, false);
    }
    public void screwdriver(boolean sneaking) {
        duration += sneaking ? 20 : 1;
    }
    public void cutter(boolean sneaking) {
        strength = sneaking ? (strength == 1 ? 15 : strength - 1) : strength % 15 + 1;
    }
    public void softHammer(boolean sneaking) {
        if (sneaking) glowInverted = !glowInverted;
        else { inverted = !inverted; active = !active; }
    }
    public void monkeyWrench(boolean sneaking) {
        if (lampMode) lampMode = false;
        else if (duration > 0) { lampMode = sneaking; duration = 0; }
        else duration = sneaking ? 20 : 1;
    }
    public void chisel(boolean sneaking) {
        if (sneaking) { designType = (designType + 1) % DESIGNS.length; designIndex = 0; }
        else designIndex = (designIndex + 1) % DESIGNS[designType];
    }
}
