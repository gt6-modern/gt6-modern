// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

/**
 * Pure sensor signal computation, a behavioral port of the pinned legacy
 * {@code MultiTileEntitySensorTE.onServerTickPost} mode switch (legacy commit
 * 3703e403) plus the {@code UT.Code.scale}/{@code bind4}/{@code bind16} helpers
 * it relies on.
 *
 * <p>Legacy invariants carried over:</p>
 * <ul>
 *   <li>redstone output is always bound to 0..15 (legacy {@code bind4});</li>
 *   <li>the displayed number is bound to 0..65535 (legacy {@code bind16});</li>
 *   <li>{@code scale(value, max, 15)} returns 0 for {@code value <= 0}, 15 for
 *       {@code value >= max}, and {@code 1 + value * 14 / max} otherwise
 *       (integer division);</li>
 *   <li>PERCENT displays {@code 100 * value / max} (0 when {@code max <= 0})
 *       and scales that display onto redstone 0..15;</li>
 *   <li>FULL is {@code value >= max} (inclusive), NOT_FULL is its inverse;</li>
 *   <li>DISPLAY shows the raw measured value and emits no redstone.</li>
 * </ul>
 */
public final class SensorRedstoneLogic {
    private SensorRedstoneLogic() {
    }

    /** One computed sensor result: 0..15 redstone level plus 0..65535 display. */
    public record SensorSignal(int redstone, int displayed) {
    }

    public static SensorSignal compute(SensorMode mode, long setPoint, long value, long max) {
        return switch (mode) {
            case DISPLAY -> new SensorSignal(0, bind16(value));
            case GREATER -> new SensorSignal(value > setPoint ? 15 : 0, bind16(value));
            case EQUAL -> new SensorSignal(value == setPoint ? 15 : 0, bind16(value));
            case SMALLER -> new SensorSignal(value < setPoint ? 15 : 0, bind16(value));
            case SCALE -> new SensorSignal(bind4(scale(value, setPoint, 15)), bind16(value));
            case PERCENT -> {
                long percent = max > 0 ? clampLong(value * 100L / max) : 0;
                yield new SensorSignal(bind4(scale(percent, 100L, 15)), bind16(percent));
            }
            case FULL -> new SensorSignal(value >= max ? 15 : 0, bind16(value));
            case NOT_FULL -> new SensorSignal(value >= max ? 0 : 15, bind16(value));
        };
    }

    /** Legacy {@code UT.Code.scale(value, max, scale, invert=false)}. */
    public static long scale(long value, long max, long scale) {
        if (value <= 0) return 0;
        if (value >= max) return scale;
        if (scale <= 2) return 1;
        return 1 + (value * (scale - 1)) / max;
    }

    /** Legacy {@code UT.Code.bind4}: clamps to 0..15. */
    public static int bind4(long raw) {
        return (int) Math.max(0, Math.min(15, raw));
    }

    /** Legacy {@code UT.Code.bind16}: clamps to 0..65535. */
    public static int bind16(long raw) {
        return (int) Math.max(0, Math.min(65535, raw));
    }

    private static long clampLong(long raw) {
        return Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, raw));
    }
}
