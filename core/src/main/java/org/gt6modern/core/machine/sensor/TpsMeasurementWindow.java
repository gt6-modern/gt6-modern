// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

/**
 * Pure, per-instance TPS measurement window ported from the pinned legacy
 * {@code MultiTileEntityTPSmeter} (legacy commit 3703e403).
 *
 * <p>Legacy behavior: the meter keeps {@code mTime} and {@code mCurrentTime}
 * fields. Its {@code onTick2} runs on a 20-tick cadence (see
 * {@code getTickRate() == 20}); it diffs wall-clock milliseconds since the
 * previous sample and computes
 * {@code (tickRate * 100_000) / deltaMillis}, defaulting to 2000 when the
 * delta is not positive. With {@code tickRate == 20} that is
 * {@code 2_000_000 / deltaMillis}. The reported value is in hundredths of a
 * TPS (1 / 100 TPS units) against a fixed max of 2000, i.e. 2000 represents
 * 20.00 TPS.</p>
 *
 * <p>This class contains NO Minecraft types, NO global/framework state and NO
 * event listener: each instance owns its own clock and counters. A fresh
 * instance starts at value {@code 2000} (matching legacy field initialisation)
 * and anchors its clock at the supplied construction-time millisecond value.</p>
 *
 * <p>Fast positive samples are deliberately NOT capped at 2000 (the legacy
 * code has no upper clamp); only non-positive deltas fall back to 2000.</p>
 */
public final class TpsMeasurementWindow {
    /** Legacy {@code getTickRate()} for the TPS meter. */
    public static final int TICK_RATE = 20;
    /** Fixed reporting max, matching legacy {@code getCurrentMax()}. */
    public static final long MAX = 2000L;
    /** Legacy default/fallback value. */
    public static final long FALLBACK = 2000L;

    private long lastSampleMillis;
    private long value = FALLBACK;
    private long loadedTicks;

    /**
     * Creates a window whose initial sample timestamp is the supplied wall-clock
     * millisecond value. Production passes {@code System.currentTimeMillis()}.
     */
    public TpsMeasurementWindow(long initialMillis) {
        this.lastSampleMillis = initialMillis;
    }

    /**
     * Called once per loaded server tick. Counts ticks and, every
     * {@link #TICK_RATE} loaded ticks, recomputes the value using the delta
     * since the previous sample. A non-positive delta yields {@link #FALLBACK};
     * a fast positive delta is not capped. If no calls arrive between two
     * samples, the next sample still uses the delta since the previous sampled
     * timestamp (the gap is included); the timestamp is never re-anchored by a
     * caller.
     *
     * @param nowMillis current wall-clock millisecond value
     * @return this window (fluent, for convenience)
     */
    public TpsMeasurementWindow onLoadedTick(long nowMillis) {
        loadedTicks++;
        if (loadedTicks % TICK_RATE == 0L) {
            long delta = nowMillis - lastSampleMillis;
            lastSampleMillis = nowMillis;
            value = delta > 0L ? (TICK_RATE * 100_000L) / delta : FALLBACK;
        }
        return this;
    }

    /** Number of loaded server ticks offered so far. */
    public long loadedTicks() {
        return loadedTicks;
    }

    /** Last computed TPS value in 1/100 TPS units (legacy {@code mCurrentTime}). */
    public long value() {
        return value;
    }

    /** Measured reading against the fixed legacy max. */
    public SensorReading reading() {
        return new SensorReading(value, MAX);
    }
}
