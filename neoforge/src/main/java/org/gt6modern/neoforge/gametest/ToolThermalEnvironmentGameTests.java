// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolThermalEnvironmentGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void sameBiomeAtDifferentAltitudesUsesPositionalTemperature(GameTestHelper helper) {
        var origin = helper.absolutePos(BlockPos.ZERO);
        var low = new BlockPos(origin.getX(), 64, origin.getZ());
        var high = new BlockPos(origin.getX(), 300, origin.getZ());
        var lowBiome = helper.getLevel().getBiome(low).value();
        var highBiome = helper.getLevel().getBiome(high).value();
        if (lowBiome.getBaseTemperature() != highBiome.getBaseTemperature())
            throw new GameTestAssertException("fixture requires equal base biome temperatures");
        long lowExpected = Math.max(1, (long) (270 + lowBiome.getTemperature(low) * 20));
        long highExpected = Math.max(1, (long) (270 + highBiome.getTemperature(high) * 20));
        if (lowExpected == highExpected) throw new GameTestAssertException("fixture must distinguish altitude cooling");
        if (ToolThermalEnvironment.ambientKelvin(helper.getLevel(), low) != lowExpected
                || ToolThermalEnvironment.ambientKelvin(helper.getLevel(), high) != highExpected)
            throw new GameTestAssertException("thermal environment discarded positional altitude temperature");
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualLowAltitudeBiomeTemperatureDoesNotBecomeDefaultRoomTemperature(GameTestHelper helper) {
        var origin = helper.absolutePos(BlockPos.ZERO);
        var lowAltitude = new BlockPos(origin.getX(), 64, origin.getZ());
        // WD408–413: C=273, hence 270+biomeTemperature*20. Y64 avoids the altitude correction.
        long expected = Math.max(1, (long) (270 + helper.getLevel().getBiome(lowAltitude).value().getBaseTemperature() * 20));
        if (expected == 293) throw new GameTestAssertException("fixture must exercise a real non-default biome temperature");
        if (ToolThermalEnvironment.ambientKelvin(helper.getLevel(), lowAltitude) != expected)
            throw new GameTestAssertException("thermal environment ignored actual biome temperature: expected " + expected);
        helper.succeed();
    }
}
