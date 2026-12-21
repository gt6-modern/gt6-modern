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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSmelteryRainGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);
    private static final String BATCH = "tool_smeltery_rain";

    private static GameTestWeather.Snapshot savedWeather;

    @BeforeBatch(batch = BATCH)
    public static void isolateWeatherBeforeBatch(ServerLevel level) {
        savedWeather = GameTestWeather.capture(level);
    }

    @AfterBatch(batch = BATCH)
    public static void restoreWeatherAfterBatch(ServerLevel level) {
        GameTestWeather.restore(level, savedWeather);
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
}
