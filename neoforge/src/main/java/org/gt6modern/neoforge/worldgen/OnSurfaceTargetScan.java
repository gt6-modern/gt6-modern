// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;

/**
 * T127G task 10 (D097): the {@code WorldgenOnSurface.generate} port
 * (WorldgenOnSurface.java L48-L80) shared by the ground-log, tree and
 * plant features.
 *
 * <p>Legacy semantics carried over: {@code amount} random target columns
 * (one nextInt(16) pair each, duplicates collapse); each target rolled at
 * {@code 1/probability}; the sky ray scans from
 * {@code min(height-1, minH*2+16)} down to {@code min(height-2, seaLevel-
 * 1)} - non-opaque blocks are skipped except fluids, wood and leaves are
 * skipped like non-opaque ones, farmland stops the ray - and the first
 * opaque or fluid contact receives the placement callback. The Overworld
 * ceiling formula uses the modern sea level (63).</p>
 */
final class OnSurfaceTargetScan {
    private OnSurfaceTargetScan() {
    }

    /** The contact callback: position plus the contacted state. */
    interface Contact {
        void accept(BlockPos pos, BlockState state);
    }

    static void scan(
        WorldGenLevel level, ChunkPos chunk, RandomSource random,
        int amount, int probability, Contact contact
    ) {
        int minScanY = Math.min(level.getMaxBuildHeight() - 2, level.getSeaLevel() - 1);
        int maxScanY = Math.min(level.getMaxBuildHeight() - 1, minScanY * 2 + 16);
        boolean[][] targets = new boolean[16][16];
        for (int i = 0; i < amount; i++) {
            targets[random.nextInt(16)][random.nextInt(16)] = true;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                if (!targets[localX][localZ] || random.nextInt(probability) != 0) {
                    continue;
                }
                int x = chunk.getMinBlockX() + localX;
                int z = chunk.getMinBlockZ() + localZ;
                for (int y = maxScanY; y >= minScanY; y--) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() == Blocks.FARMLAND) {
                        break;
                    }
                    boolean liquid = !state.getFluidState().isEmpty();
                    if (!liquid) {
                        if (!state.isSolidRender(level, cursor)
                            || state.is(BlockTags.LOGS)
                            || state.is(BlockTags.LEAVES)) {
                            continue;
                        }
                    }
                    contact.accept(cursor.immutable(), state);
                    break;
                }
            }
        }
    }
}
