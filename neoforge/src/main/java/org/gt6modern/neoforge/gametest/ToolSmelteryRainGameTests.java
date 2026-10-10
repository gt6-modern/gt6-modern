// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSmelteryRainGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);
    private static final String BATCH = "tool_smeltery_rain";

    private static WeatherSnapshot savedWeather;

    @BeforeBatch(batch = BATCH)
    public static void isolateWeatherBeforeBatch(ServerLevel level) {
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        boolean raining = data.isRaining();
        boolean thundering = data.isThundering();
        int clearWeatherTime = data.getClearWeatherTime();
        int rainTime = data.getRainTime();
        int thunderTime = data.getThunderTime();
        float rainLevel = level.getRainLevel(1.0F);
        // Level.getThunderLevel(1.0F) returns raw thunder multiplied by live rain, so temporarily
        // force live rain to 1.0F to read the raw thunder, then immediately restore live rain in
        // finally (no intervening tick).
        float savedRain = level.getRainLevel(1.0F);
        level.setRainLevel(1.0F);
        float rawThunder;
        try {
            rawThunder = level.getThunderLevel(1.0F);
        } finally {
            level.setRainLevel(savedRain);
        }
        savedWeather = new WeatherSnapshot(raining, thundering, clearWeatherTime, rainTime, thunderTime,
            rainLevel, rawThunder);
    }

    @AfterBatch(batch = BATCH)
    public static void restoreWeatherAfterBatch(ServerLevel level) {
        WeatherSnapshot snapshot = savedWeather;
        if (snapshot == null) return;
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        // Restore data flags and timers individually (setWeatherParameters cannot preserve differing
        // rain/thunder timers), then live levels.
        data.setRaining(snapshot.raining());
        data.setThundering(snapshot.thundering());
        data.setClearWeatherTime(snapshot.clearWeatherTime());
        data.setRainTime(snapshot.rainTime());
        data.setThunderTime(snapshot.thunderTime());
        level.setRainLevel(snapshot.rainLevel());
        level.setThunderLevel(snapshot.rawThunder());
        savedWeather = null;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650, skyAccess = true, batch = BATCH)
    public void smelteryOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1024")));
        var smeltery = (ToolSmelteryBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(RELATIVE));
        helper.getLevel().setWeatherParameters(0, 1000, true, false);
        helper.succeedWhen(() -> {
            CompoundTag thermal = smeltery.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_smeltery").getCompound("thermal");
            long water = 0;
            for (Tag element : thermal.getList("contents", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) element;
                if (entry.getString("material").endsWith(":water")) water += entry.getLong("amount");
            }
            if (water <= 0) throw new GameTestAssertException(
                "open warm rain did not enter the smeltery on its source cadence");
        });
    }

    private record WeatherSnapshot(boolean raining, boolean thundering, int clearWeatherTime,
                                   int rainTime, int thunderTime, float rainLevel, float rawThunder) {
    }
}
