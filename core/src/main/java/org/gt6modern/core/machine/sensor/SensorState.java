// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.Arrays;
import java.util.Objects;

/**
 * Mutable sensor runtime state (mode + hex flag + programmable set point +
 * last computed signal) plus the legacy averaging ring buffer and current
 * value/max, mirroring the legacy {@code mMode}/{@code mSetNumber}/{@code
 * mRedstone}/{@code mDisplayedNumber}/{@code mValues}/{@code mIndex}/{@code
 * mCurrentValue}/{@code mCurrentMax} fields of the pinned legacy sensor base
 * class (legacy commit 3703e403, {@code MultiTileEntitySensorTE}).
 *
 * <p>Legacy invariants carried over:</p>
 * <ul>
 *   <li>mode switches reset the emitted redstone to 0, exactly like the
 *       legacy screwdriver mode cycling, but keep the hex flag;</li>
 *   <li>the averaging window is a zero-filled {@code int[]} of length
 *       1..32767; {@code mIndex} advances before writing the newest sample and
 *       {@code mCurrentValue} is the average over ALL ring entries (zeros
 *       included) using a long sum and Java integer division;</li>
 *   <li>{@code mCurrentMax} is the latest sample's max, not averaged;</li>
 *   <li>the displayed number is derived from the averaged value; DISPLAY
 *       truncates the signed int to an unsigned short (legacy
 *       {@code UT.Code.unsignS((short)value)});</li>
 *   <li>the decimal set point panel is bounded to 0..9999; the hex panel
 *       (when the hex flag is set) is bounded to 0..65535.</li>
 * </ul>
 */
public final class SensorState {
    private static final int MAX_DECIMAL_SET_POINT = 9999;
    private static final int MAX_HEX_SET_POINT = 65535;
    private static final int MIN_AVERAGING = 1;
    private static final int MAX_AVERAGING = 32767;

    private SensorMode mode;
    private boolean hexadecimal;
    private int setPoint;
    private int redstone;
    private int displayed;
    private int currentValue;
    private int currentMax;
    private int[] averagingValues = new int[1];
    private int averagingIndex;

    public SensorState() {
        this(SensorMode.DISPLAY, 0);
    }

    public SensorState(SensorMode mode, int setPoint) {
        this.mode = Objects.requireNonNull(mode, "mode");
        // Constructor preserves the legacy decimal clamp regardless of hex.
        this.setPoint = clampSetPoint(setPoint, MAX_DECIMAL_SET_POINT);
    }

    /**
     * Feeds one measured sample and returns true when the redstone output changed.
     * The value/max are saturated to the signed int range, the ring index advances
     * before writing, {@code currentValue} becomes the average over ALL ring
     * entries, and the max is the latest sample.
     */
    public boolean tick(long value, long max) {
        currentMax = saturateToInt(max);
        averagingIndex = (averagingIndex + 1) % averagingValues.length;
        averagingValues[averagingIndex] = saturateToInt(value);
        long sum = 0L;
        for (int entry : averagingValues) {
            sum += entry;
        }
        currentValue = (int) (sum / averagingValues.length);
        SensorRedstoneLogic.SensorSignal signal =
            SensorRedstoneLogic.compute(mode, setPoint, currentValue, currentMax);
        boolean changed = signal.redstone() != redstone;
        redstone = signal.redstone();
        displayed = signal.displayed();
        return changed;
    }

    /** Clears unavailable-measurement output without sampling or changing retained state. */
    public void clearRedstoneOutput() {
        redstone = 0;
    }

    /** Legacy screwdriver behavior: advance the mode and drop the redstone output. */
    public void cycleMode() {
        mode = mode.next();
        if (redstone != 0) redstone = 0;
    }

    /**
     * Replaces the averaging window with a new zero-filled array of {@code length}
     * entries, saturating the length to 1..32767. The retained index is normalized
     * modulo the new length. Current outputs are NOT recomputed immediately.
     */
    public void setAveragingLength(int length) {
        int bounded = Math.max(MIN_AVERAGING, Math.min(MAX_AVERAGING, length));
        averagingValues = new int[bounded];
        averagingIndex = averagingIndex % bounded;
    }

    /**
     * Adjusts the set point by signed steps using the hex (65535) or decimal
     * (9999) bound. The steps are applied first, then the result is clamped, so
     * a set point retained above the decimal bound is truncated on the next
     * decimal edit (and vice versa) rather than pre-clamped.
     */
    public void adjustSetPoint(int steps) {
        int max = hexadecimal ? MAX_HEX_SET_POINT : MAX_DECIMAL_SET_POINT;
        long adjusted = (long) setPoint + steps;
        setPoint = clampSetPoint(adjusted, max);
    }

    /**
     * Sets the set point. The hex flag is preserved: when hexadecimal is active
     * the bound is 0..65535, otherwise the legacy decimal bound is 0..9999.
     */
    public void setSetPoint(int setPoint) {
        int max = hexadecimal ? MAX_HEX_SET_POINT : MAX_DECIMAL_SET_POINT;
        this.setPoint = clampSetPoint(setPoint, max);
    }

    /** Legacy soft-hammer reset: clears all runtime state. */
    public void reset() {
        mode = SensorMode.DISPLAY;
        hexadecimal = false;
        setPoint = 0;
        redstone = 0;
        displayed = 0;
        currentValue = 0;
        currentMax = 0;
        averagingValues = new int[1];
        averagingIndex = 0;
    }

    public SensorMode mode() {
        return mode;
    }

    public boolean hexadecimal() {
        return hexadecimal;
    }

    /**
     * Toggles the hex display flag. The existing set point is NOT truncated; it
     * is only re-clamped when a decimal/hex edit occurs (see {@link #adjustSetPoint}
     * and {@link #setSetPoint}).
     */
    public void toggleHexadecimal() {
        hexadecimal = !hexadecimal;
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

    /** The averaged value over the whole ring, matching legacy {@code mCurrentValue}. */
    public int currentValue() {
        return currentValue;
    }

    /** The latest sample's max, not averaged, matching legacy {@code mCurrentMax}. */
    public int currentMax() {
        return currentMax;
    }

    public int averagingLength() {
        return averagingValues.length;
    }

    public int averagingIndex() {
        return averagingIndex;
    }

    /** Defensive copy of the averaging ring buffer. */
    public int[] averagingValues() {
        return Arrays.copyOf(averagingValues, averagingValues.length);
    }

    /** Immutable, versionable snapshot of all sensor state. */
    public record Snapshot(
        SensorMode mode,
        boolean hexadecimal,
        int setPoint,
        int redstone,
        int displayed,
        int currentValue,
        int currentMax,
        int averagingIndex,
        int[] averagingValues) {

        public Snapshot {
            Objects.requireNonNull(mode, "mode");
            averagingValues = Arrays.copyOf(averagingValues, averagingValues.length);
        }

        @Override
        public int[] averagingValues() {
            return Arrays.copyOf(averagingValues, averagingValues.length);
        }
    }

    /** Returns a snapshot of the current state with a defensive copy of the ring. */
    public Snapshot snapshot() {
        return new Snapshot(
            mode, hexadecimal, setPoint, redstone, displayed,
            currentValue, currentMax, averagingIndex, averagingValues);
    }

    /**
     * Restores all state from a snapshot. Validates ring bounds, index, mode,
     * set point 0..65535, redstone 0..15 and display 0..65535; throws
     * {@link IllegalArgumentException} on invalid input.
     */
    public static SensorState restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.mode() == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        if (snapshot.setPoint() < 0 || snapshot.setPoint() > MAX_HEX_SET_POINT) {
            throw new IllegalArgumentException("setPoint out of range: " + snapshot.setPoint());
        }
        if (snapshot.redstone() < 0 || snapshot.redstone() > 15) {
            throw new IllegalArgumentException("redstone out of range: " + snapshot.redstone());
        }
        if (snapshot.displayed() < 0 || snapshot.displayed() > 65535) {
            throw new IllegalArgumentException("displayed out of range: " + snapshot.displayed());
        }
        int length = snapshot.averagingValues().length;
        if (length < MIN_AVERAGING || length > MAX_AVERAGING) {
            throw new IllegalArgumentException("averaging length out of range: " + length);
        }
        if (snapshot.averagingIndex() < 0 || snapshot.averagingIndex() >= length) {
            throw new IllegalArgumentException("averaging index out of range: " + snapshot.averagingIndex());
        }

        SensorState state = new SensorState(snapshot.mode(), 0);
        state.hexadecimal = snapshot.hexadecimal();
        state.setPoint = snapshot.setPoint();
        state.redstone = snapshot.redstone();
        state.displayed = snapshot.displayed();
        state.currentValue = snapshot.currentValue();
        state.currentMax = snapshot.currentMax();
        state.averagingIndex = snapshot.averagingIndex();
        state.averagingValues = snapshot.averagingValues();
        return state;
    }

    private static int clampSetPoint(long candidate, int max) {
        return (int) Math.max(0L, Math.min(max, candidate));
    }

    private static int saturateToInt(long raw) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, raw));
    }
}
