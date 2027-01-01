// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.bee.BumbleGenes;

/** Fixed-time dimension regression for the real hive gene generation path. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BumbleHiveFeatureGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void fixedTimeDimensionsPreserveHiveDayNightGenes(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(nether != null && end != null, "The vanilla Nether and End must be loaded");
        helper.assertTrue(nether.dimensionType().hasFixedTime() && end.dimensionType().hasFixedTime(),
            "Both dimensions must retain their vanilla fixed time");
        helper.assertTrue(!nether.isDay() && !end.isDay(), "Level.isDay excludes both fixed-time dimensions");

        BumbleGenes netherGenes = BumbleHiveFeature.environmentGenes(nether, new BlockPos(0, 64, 0), new Random(42));
        BumbleGenes endGenes = BumbleHiveFeature.environmentGenes(end, new BlockPos(0, 64, 0), new Random(42));
        helper.assertTrue(!netherGenes.dayActive() && netherGenes.nightActive(),
            "Nether hives must be night-active at the fixed midnight");
        helper.assertTrue(endGenes.dayActive() && !endGenes.nightActive(),
            "End hives must be day-active at the fixed midday");
        helper.succeed();
    }
}
