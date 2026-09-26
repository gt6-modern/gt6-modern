// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

/**
 * Sensor redstone/display modes, ported 1:1 from the pinned legacy
 * {@code MultiTileEntitySensorTE} MODE_* constants (legacy commit 3703e403).
 *
 * <p>Legacy byte ids are kept as the persisted representation; the numeric
 * order matches the legacy screwdriver cycling order.</p>
 */
public enum SensorMode {
    /** Show the measured value; no redstone output. */
    DISPLAY(0),
    /** Redstone scales displayed {@code 100 * value / max} onto 0..15. */
    PERCENT(1),
    /** Redstone 15 while {@code value > setPoint}. */
    GREATER(2),
    /** Redstone 15 while {@code value == setPoint}. */
    EQUAL(3),
    /** Redstone 15 while {@code value < setPoint}. */
    SMALLER(4),
    /** Redstone scales {@code value} against {@code setPoint} onto 0..15. */
    SCALE(5),
    /** Redstone 15 while {@code value >= max}. */
    FULL(6),
    /** Redstone 15 while {@code value < max}. */
    NOT_FULL(7);

    private final int legacyByte;

    SensorMode(int legacyByte) {
        this.legacyByte = legacyByte;
    }

    public int legacyByte() {
        return legacyByte;
    }

    /** Cycles to the next mode in legacy screwdriver order (wrapping). */
    public SensorMode next() {
        SensorMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static SensorMode ofLegacyByte(int legacyByte) {
        SensorMode[] values = values();
        int index = legacyByte % values.length;
        if (index < 0) index += values.length;
        return values[index];
    }
}
