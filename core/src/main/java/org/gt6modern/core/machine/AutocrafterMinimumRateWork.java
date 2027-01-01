// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Fixed-rate view of the source Autocrafter work and minimum-power overclock rule. */
public record AutocrafterMinimumRateWork(long durationTicks, long rate) {
    private static final long SOURCE_DURATION_TICKS = 1024;
    private static final long SOURCE_ENERGY_PER_TICK = 16;
    private static final int OVERCLOCK_RATE_FACTOR = 4;
    private static final int OVERCLOCK_WORK_FACTOR = 2;

    // 源 RecipeMapAutocrafting L130、MultiTileEntityBasicMachine L768–773。
    // 固定速率执行器使用源机器的最小功率工作量；不模拟旧版每 tick 可变功率。
    public static AutocrafterMinimumRateWork forConfig(BasicProcessingConfig config) {
        long duration = SOURCE_DURATION_TICKS;
        long rate = SOURCE_ENERGY_PER_TICK;
        while (rate < config.minimumInputUnits() && rate <= config.maximumInputUnits() / OVERCLOCK_RATE_FACTOR) {
            rate = Math.multiplyExact(rate, OVERCLOCK_RATE_FACTOR);
            duration = Math.multiplyExact(duration, OVERCLOCK_WORK_FACTOR) / OVERCLOCK_RATE_FACTOR;
        }
        return new AutocrafterMinimumRateWork(duration, rate);
    }
}
