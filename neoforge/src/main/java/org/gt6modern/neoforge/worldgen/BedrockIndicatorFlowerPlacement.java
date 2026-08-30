// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.BedrockIndicatorFlower;
import org.gt6modern.core.worldgen.BedrockIndicatorFlowerPlacementPlanner;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.NetherWorldgenSemantics;
import org.gt6modern.neoforge.block.BedrockIndicatorFlowerBlock;
import org.gt6modern.neoforge.registration.BedrockIndicatorFlowerBlocks;

/** Minecraft host/safety adapter for the pure indicator-flower planner. */
final class BedrockIndicatorFlowerPlacement {
    private BedrockIndicatorFlowerPlacement() {
    }

    static int place(
        WorldGenLevel level,
        ChunkPos chunk,
        ResourceKey<Level> dimension,
        BedrockOreDefinition.IndicatorFlower flower,
        boolean indicatorRocks,
        Random random
    ) {
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        return BedrockIndicatorFlowerPlacementPlanner.place(
            flower,
            indicatorRocks,
            new BedrockIndicatorFlowerPlacementPlanner.Access() {
                @Override
                public boolean writableColumn(int x, int z) {
                    // Legacy's outer 32x32 ring crossed chunk boundaries.
                    // Modern worldgen clips those samples to the owning chunk
                    // to avoid cross-chunk reads and concurrent writes.
                    return (x >> 4) == chunk.x && (z >> 4) == chunk.z;
                }

                @Override
                public BedrockIndicatorFlowerPlacementPlanner.CellKind cell(
                    int x, int y, int z
                ) {
                    position.set(x, y, z);
                    BlockState state = level.getBlockState(position);
                    if (!state.getFluidState().isEmpty()) {
                        return BedrockIndicatorFlowerPlacementPlanner.CellKind.LIQUID;
                    }
                    if (state.is(Blocks.FARMLAND)) {
                        return BedrockIndicatorFlowerPlacementPlanner.CellKind.FARMLAND;
                    }
                    if (!state.isSolidRender(level, position)) {
                        return BedrockIndicatorFlowerPlacementPlanner.CellKind.NON_OPAQUE;
                    }
                    if (state.is(BlockTags.LOGS)) {
                        return BedrockIndicatorFlowerPlacementPlanner.CellKind.WOOD;
                    }
                    if (state.is(BlockTags.LEAVES)) {
                        return BedrockIndicatorFlowerPlacementPlanner.CellKind.LEAVES;
                    }
                    return BedrockIndicatorFlowerPlacementPlanner.CellKind.OTHER_OPAQUE;
                }

                @Override
                public boolean replaceable(int x, int y, int z) {
                    position.set(x, y, z);
                    return level.ensureCanWrite(position)
                        && isReplaceableAbove(level.getBlockState(position));
                }

                @Override
                public boolean flowerAttemptAllowed(int x, int y, int z) {
                    position.set(x, y, z);
                    BlockState state = level.getBlockState(position);
                    // Legacy Blocks.dirt covered normal, coarse, and podzol
                    // metadata and was excluded before flower/rock arbitration.
                    return !state.is(Blocks.DIRT)
                        && !state.is(Blocks.COARSE_DIRT)
                        && !state.is(Blocks.PODZOL);
                }

                @Override
                public boolean supports(
                    BedrockIndicatorFlower indicator,
                    int x,
                    int y,
                    int z
                ) {
                    position.set(x, y, z);
                    return BedrockIndicatorFlowerBlock.isSupportedGround(
                        indicator, level.getBlockState(position)
                    );
                }

                @Override
                public void place(
                    BedrockIndicatorFlower indicator,
                    int x,
                    int y,
                    int z
                ) {
                    position.set(x, y, z);
                    if (level.ensureCanWrite(position)) {
                        level.setBlock(
                            position,
                            BedrockIndicatorFlowerBlocks.block(indicator)
                                .defaultBlockState(),
                            Block.UPDATE_CLIENTS
                        );
                    }
                }
            },
            chunk.getMinBlockX(),
            chunk.getMinBlockZ(),
            level.getMaxBuildHeight(),
            waterSurfaceY(dimension, level.getSeaLevel()),
            random::nextInt
        );
    }

    static int waterSurfaceY(ResourceKey<Level> dimension, int seaLevel) {
        return Level.NETHER.equals(dimension)
            ? NetherWorldgenSemantics.WATER_LEVEL
            : seaLevel - 1;
    }

    /** Modern translation of legacy {@code WD.easyRep}, including leaves. */
    static boolean isReplaceableAbove(BlockState state) {
        return isReplaceableAbove(state, state.is(BlockTags.LEAVES));
    }

    static boolean isReplaceableAbove(BlockState state, boolean leaves) {
        return state.canBeReplaced() || leaves;
    }
}
