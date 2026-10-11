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
 *   <li>raw value and max are saturated to the signed int range, and the set
 *       point is clamped to the unsigned 16-bit range (0..65535);</li>
 *   <li>redstone output is always bound to 0..15 (legacy {@code bind4});</li>
 *   <li>DISPLAY emits no redstone and truncates the value to an unsigned short
 *       ({@code signed int & 65535});</li>
 *   <li>{@code scale(value, max, 15)} returns 0 for {@code value <= 0}, 15 for
 *       {@code value >= max}, and {@code 1 + value * 14 / max} otherwise
 *       (integer division);</li>
 *   <li>PERCENT displays {@code 100 * value / max} (0 when {@code max <= 0})
 *       and scales that display onto redstone 0..15;</li>
 *   <li>GREATER/EQUAL/SMALLER/SCALE/FULL/NOT_FULL always display the clamped
 *       set point and compare against the current value;</li>
 *   <li>FULL is {@code value >= max} (inclusive), NOT_FULL is its inverse.</li>
 * </ul>
 */
public final class SensorRedstoneLogic {
    private static final int MAX_HEX_SET_POINT = 65535;

    private SensorRedstoneLogic() {
    }

    /** One computed sensor result: 0..15 redstone level plus 0..65535 display. */
    public record SensorSignal(int redstone, int displayed) {
    }

    public static SensorSignal compute(SensorMode mode, long setPoint, long value, long max) {
        int v = saturateToInt(value);
        int m = saturateToInt(max);
        int set = (int) Math.max(0L, Math.min(MAX_HEX_SET_POINT, setPoint));
        return switch (mode) {
            case DISPLAY -> new SensorSignal(0, v & 0xFFFF);
            case GREATER -> new SensorSignal(v > set ? 15 : 0, set);
            case EQUAL -> new SensorSignal(v == set ? 15 : 0, set);
            case SMALLER -> new SensorSignal(v < set ? 15 : 0, set);
            case SCALE -> new SensorSignal(bind4(scale(v, set, 15)), set);
            case PERCENT -> {
                int percent = m > 0 ? saturateToInt((v * 100L) / m) : 0;
                yield new SensorSignal(bind4(scale(percent, 100L, 15)), percent & 0xFFFF);
            }
            case FULL -> new SensorSignal(v >= m ? 15 : 0, set);
            case NOT_FULL -> new SensorSignal(v >= m ? 0 : 15, set);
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

    private static int saturateToInt(long raw) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, raw));
    }
}
