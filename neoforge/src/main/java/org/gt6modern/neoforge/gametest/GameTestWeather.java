// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * Level-wide weather and day-time fixture isolation for GameTests.
 *
 * <p>Weather ({@code raining}/{@code thundering} data flags, their countdown timers, the live
 * rain/thunder levels) and day time belong to the whole {@link ServerLevel}, not to a test
 * structure. Two tests in the same GameTest batch run concurrently and share that state, so a
 * test that pins clear weather ({@code clearWeatherTime > 0}) forces rain off for every test
 * beside it — which is how {@code mixingBowlOpenWarmRain...} and the jug rain test failed only
 * in combined runs. Weather-sensitive tests therefore run in a dedicated batch and bracket it
 * with this snapshot: {@code @BeforeBatch} captures, {@code @AfterBatch} restores, so no state
 * escapes into the following batch either.</p>
 */
public final class GameTestWeather {
    private GameTestWeather() {
    }

    /** Everything a test can disturb about weather and day time, as one value. */
    public record Snapshot(boolean raining, boolean thundering, int clearWeatherTime,
                           int rainTime, int thunderTime, float rainLevel, float rawThunder,
                           long dayTime) {
    }

    public static Snapshot capture(ServerLevel level) {
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        float rainLevel = level.getRainLevel(1.0F);
        // Level.getThunderLevel(1.0F) returns raw thunder multiplied by live rain, so
        // temporarily force live rain to 1.0F to read the raw thunder, then restore it in
        // finally (no intervening tick).
        level.setRainLevel(1.0F);
        float rawThunder;
        try {
            rawThunder = level.getThunderLevel(1.0F);
        } finally {
            level.setRainLevel(rainLevel);
        }
        return new Snapshot(data.isRaining(), data.isThundering(), data.getClearWeatherTime(),
            data.getRainTime(), data.getThunderTime(), rainLevel, rawThunder, level.getDayTime());
    }

    public static void restore(ServerLevel level, Snapshot snapshot) {
        if (snapshot == null) return;
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        // Restore the data flags and timers individually (setWeatherParameters cannot preserve
        // differing rain/thunder timers), then the live levels and the clock.
        data.setRaining(snapshot.raining());
        data.setThundering(snapshot.thundering());
        data.setClearWeatherTime(snapshot.clearWeatherTime());
        data.setRainTime(snapshot.rainTime());
        data.setThunderTime(snapshot.thunderTime());
        level.setRainLevel(snapshot.rainLevel());
        level.setThunderLevel(snapshot.rawThunder());
        level.setDayTime(snapshot.dayTime());
    }
}
