// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Removes Minecraft's noise-router copper/iron veins before normal decoration.
 * Those veins are not placed features, so a biome remove_features modifier cannot
 * disable them. Running at raw_generation also avoids touching later structures or
 * modded placed features that deliberately use the same block IDs.
 */
public final class VanillaNoiseVeinCleanupFeature
        extends Feature<NoneFeatureConfiguration> {
    static final int MINIMUM_Y = -60;
    static final int MAXIMUM_Y = 50;

    public VanillaNoiseVeinCleanupFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = new ChunkPos(context.origin());
        int minimumY = Math.max(level.getMinBuildHeight(), MINIMUM_Y);
        int maximumY = Math.min(level.getMaxBuildHeight() - 1, MAXIMUM_Y);
        if (minimumY > maximumY) {
            return false;
        }

        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int y = minimumY; y <= maximumY; y++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                for (int localX = 0; localX < 16; localX++) {
                    target.set(
                        chunk.getMinBlockX() + localX,
                        y,
                        chunk.getMinBlockZ() + localZ
                    );
                    BlockState replacement = replacementForNoiseVein(
                        level.getBlockState(target),
                        y
                    );
                    if (replacement != null
                        && level.ensureCanWrite(target)
                        && level.setBlock(target, replacement, Block.UPDATE_CLIENTS)) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }

    static BlockState replacementForNoiseVein(BlockState state, int y) {
        Block block = state.getBlock();
        if (y >= 0 && y <= 50
            && (block == Blocks.COPPER_ORE || block == Blocks.RAW_COPPER_BLOCK)) {
            return Blocks.GRANITE.defaultBlockState();
        }
        if (y >= -60 && y <= -8
            && (block == Blocks.DEEPSLATE_IRON_ORE || block == Blocks.RAW_IRON_BLOCK)) {
            return Blocks.TUFF.defaultBlockState();
        }
        return null;
    }
}
