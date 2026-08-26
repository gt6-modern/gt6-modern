// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.NetherClay;

/**
 * T127G-W-I3a (D101): NeoForge adapter for the legacy
 * {@code WorldgenNetherClay} pass ("nether.clay.red",
 * Loader_Worldgen.java L599, WorldgenNetherClay.java L47-L56).
 *
 * <p>Legacy semantics carried over: for every column whose noise value at
 * {@code (x, 42, z, 8)} is zero (~1/8 of columns), the netherrack cells at
 * the lava-surface band {@code waterLevel+3 .. waterLevel+2} (y34..y33 via
 * the D100 water level 31) are replaced by red clay
 * ({@code BlocksGT.Diggables} meta 3; the modern red_clay decor block,
 * registered in Gt6Blocks).</p>
 *
 * <p>Intentional difference (D101): the legacy cellular
 * {@code NoiseGenerator} texture is not byte-reproduced; the zero-crossing
 * predicate is replayed as the stable 1-in-8 column selection of
 * {@link NetherClay#columnHasClay} from the world seed.</p>
 */
public final class Gt6NetherClayFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6NetherClayFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!supportsDimension(level.getLevel().dimension())) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        long worldSeed = level.getSeed();
        Block clay = resolveTargetBlock();
        if (clay == null) {
            return false;
        }
        BlockState clayState = clay.defaultBlockState();
        ClayPlacementAccess access = new ClayPlacementAccess() {
            @Override
            public BlockState blockState(int x, int y, int z) {
                return level.getBlockState(new BlockPos(x, y, z));
            }

            @Override
            public boolean canWrite(int x, int y, int z) {
                return level.ensureCanWrite(new BlockPos(x, y, z));
            }

            @Override
            public boolean setRedClay(int x, int y, int z) {
                return level.setBlock(
                    new BlockPos(x, y, z), clayState, Block.UPDATE_CLIENTS
                );
            }
        };
        boolean replaced = false;
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int x = chunk.getMinBlockX() + i;
                int z = chunk.getMinBlockZ() + j;
                // Legacy L40: noise.get(aMinX+i, 42, aMinZ+j, 8) == 0.
                if (!NetherClay.columnHasClay(worldSeed, x, z)) {
                    continue;
                }
                replaced |= placeSelectedColumn(access, x, z);
            }
        }
        return replaced;
    }

    static boolean supportsDimension(ResourceKey<Level> dimension) {
        return Level.NETHER.equals(dimension);
    }

    static Block resolveTargetBlock() {
        return org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            NetherClay.TARGET_BLOCK_ID
        );
    }

    /** Production-used exact-host predicate for the legacy Nether clay pass. */
    static boolean isExactNetherrack(BlockState state) {
        return state.is(Blocks.NETHERRACK);
    }

    /** Production-used seam for the exact legacy y34-then-y33 column pass. */
    static boolean placeSelectedColumn(ClayPlacementAccess access, int x, int z) {
        boolean replaced = false;
        // Legacy L41: for (tY = upper; tY >= lower; tY--).
        for (int y = NetherClay.UPPER_Y; y >= NetherClay.LOWER_Y; y--) {
            if (!isExactNetherrack(access.blockState(x, y, z))
                || !access.canWrite(x, y, z)) {
                continue;
            }
            replaced |= access.setRedClay(x, y, z);
        }
        return replaced;
    }

    interface ClayPlacementAccess {
        BlockState blockState(int x, int y, int z);

        boolean canWrite(int x, int y, int z);

        boolean setRedClay(int x, int y, int z);
    }
}
