// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.Objects;

/**
 * Mutable sensor runtime state (mode + programmable set point + last computed
 * signal), mirroring the legacy {@code mMode}/{@code mSetNumber}/{@code
 * mRedstone}/{@code mDisplayedNumber} fields of the pinned legacy sensor base
 * classes (legacy commit 3703e403).
 *
 * <p>Mode switches reset the emitted redstone to 0, exactly like the legacy
 * screwdriver mode cycling ({@code if (mRedstone != 0) {mRedstone = 0;
 * causeBlockUpdate();}}). The set point is clamped to 0..9999, matching the
 * legacy front-panel button bounds for the decimal (non-hex) display mode.</p>
 */
public final class SensorState {
    private static final int MAX_SET_POINT = 9999;

    private SensorMode mode;
    private int setPoint;
    private int redstone;
    private int displayed;

    public SensorState() {
        this(SensorMode.DISPLAY, 0);
    }

    public SensorState(SensorMode mode, int setPoint) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.setPoint = clampSetPoint(setPoint);
    }

    /** Feeds one measured sample and returns true when the redstone output changed. */
    public boolean tick(long value, long max) {
        SensorRedstoneLogic.SensorSignal signal =
            SensorRedstoneLogic.compute(mode, setPoint, value, max);
        boolean changed = signal.redstone() != redstone;
        redstone = signal.redstone();
        displayed = signal.displayed();
        return changed;
    }

    /** Legacy screwdriver behavior: advance the mode and drop the redstone output. */
    public void cycleMode() {
        mode = mode.next();
        if (redstone != 0) redstone = 0;
    }

    public void setSetPoint(int setPoint) {
        this.setPoint = clampSetPoint(setPoint);
    }

    public SensorMode mode() {
        return mode;
    }

    public int setPoint() {
        return setPoint;
    }

    public int redstone() {
        return redstone;
    }

    public int displayed() {
        return displayed;
    }

    private static int clampSetPoint(int setPoint) {
        return Math.max(0, Math.min(MAX_SET_POINT, setPoint));
    }
}
