// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.neoforge.worldgen.Gt6StoneLayerFeature;
import org.gt6modern.neoforge.worldgen.StoneLayerConfiguration;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerExplicitFeatureGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualLayerFeatureUsesTheExplicitVanillaDiamondTarget(GameTestHelper helper) {
        var layers = OverworldStoneLayers.layers();
        var noise = new StoneLayerNoise(helper.getLevel().getSeed(), 0);
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos target = null;
        search:
        for (int dx = -2048; dx <= 2048; dx += 16) {
            for (int dz = -2048; dz <= 2048; dz += 16) {
                // L164's Diamond band, below L163's Emerald band: no biome assumption.
                for (int y = -56; y <= -50; y += 2) {
                    int x = base.getX() + dx;
                    int z = base.getZ() + dz;
                    int index = noise.index(x, y, z, layers.size());
                    if (!layers.get(index).layerId().equals("stone_l162")) continue;
                    boolean interior = true;
                    for (int offset = -3; offset <= 3; offset++) {
                        if (noise.index(x, y + offset, z, layers.size()) != index) interior = false;
                    }
                    if (interior) {
                        target = new BlockPos(x, y, z);
                        break search;
                    }
                }
            }
        }
        if (target == null) throw new GameTestAssertException("No natural L162 Diamond interior");
        helper.getLevel().setBlock(target, Blocks.STONE.defaultBlockState(), 3);
        new Gt6StoneLayerFeature().place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(),
            helper.getLevel().getChunkSource().getGenerator(), new LegacyRandomSource(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, target, StoneLayerConfiguration.DEFAULT));
        if (!helper.getLevel().getBlockState(target).is(Blocks.DIAMOND_ORE)) {
            throw new GameTestAssertException("Explicit layer target must be minecraft:diamond_ore, got "
                + helper.getLevel().getBlockState(target));
        }
        helper.succeed();
    }
}
