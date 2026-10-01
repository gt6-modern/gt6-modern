// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.neoforge.worldgen.Gt6StoneLayerFeature;
import org.gt6modern.neoforge.worldgen.StoneLayerConfiguration;

/** Real-world mutation checks for the complete layer adapter. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerCompleteFeatureGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualFeatureReplacesMossyCobbleWithTheChalkPhysicalHost(GameTestHelper helper) {
        var layers = OverworldStoneLayers.layers();
        var noise = new StoneLayerNoise(helper.getLevel().getSeed(), 0);
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos target = null;
        search:
        for (int dx = -1024; dx <= 1024; dx += 16) {
            for (int dz = -1024; dz <= 1024; dz += 16) {
                for (int y = 24; y <= 128; y += 4) {
                    int index = noise.index(base.getX() + dx, y, base.getZ() + dz, layers.size());
                    if (index == 50 || index == 51) {
                        target = new BlockPos(base.getX() + dx, y, base.getZ() + dz);
                        break search;
                    }
                }
            }
        }
        if (target == null) throw new GameTestAssertException("No natural Chalk share in fixture region");
        helper.getLevel().setBlock(target, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 3);
        new Gt6StoneLayerFeature().place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(),
            helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(42), target,
            StoneLayerConfiguration.DEFAULT));
        String actual = BuiltInRegistries.BLOCK.getKey(helper.getLevel().getBlockState(target).getBlock()).toString();
        if (!actual.equals("gt6modern:mossy_marble")) {
            throw new GameTestAssertException("Chalk mossy fallback expected gt6modern:mossy_marble, got " + actual);
        }
        helper.succeed();
    }
}
