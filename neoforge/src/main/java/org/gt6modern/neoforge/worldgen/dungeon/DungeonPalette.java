// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;

/**
 * The block palette and placement context for the DungeonGT skeleton (D-3,
 * skeleton first). Maps the legacy DungeonData helpers onto vanilla blocks:
 * the legacy BlockStones primary/secondary metatype families collapse to the
 * vanilla stone-brick family (tiles/smallbricks/smooth map to stone and
 * polished stone variants; a recorded deviation).
 */
public final class DungeonPalette {
    public final WorldGenLevel level;
    public final RandomSource random;
    public final int x, y, z;
    /** legacy mColor, a random 0-15 dye index used for concrete/glass accents. */
    public final int color;

    public DungeonPalette(WorldGenLevel level, RandomSource random, int x, int y, int z, int color) {
        this.level = level;
        this.random = random;
        this.x = x;
        this.y = y;
        this.z = z;
        this.color = color;
    }

    /** legacy bricks(): random brick metas 3-5, secondary at local y == 2
     *  (the modern palette has one stone-brick stand-in, see class note). */
    public boolean bricks(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.STONE_BRICKS, 2);
    }

    /** legacy smooth(): a plain stone wall block. */
    public boolean smooth(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.STONE, 2);
    }

    /** legacy tiles(): polished stone floor tiles. */
    public boolean tiles(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.POLISHED_ANDESITE, 2);
    }

    /** legacy redstoned(): the redstone-brick load-bearing block. */
    public boolean redstoned(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.REDSTONE_BLOCK, 2);
    }

    /** legacy cobble(). */
    public boolean cobble(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.COBBLESTONE, 2);
    }

    /** legacy cobbles(): rough cobblestone filler (breakable walls). */
    public boolean cobbles(int lx, int ly, int lz) {
        return cobble(lx, ly, lz);
    }

    /** legacy chiseled(). */
    public boolean chiseled(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.CHISELED_STONE_BRICKS, 2);
    }

    /** legacy cracked(). */
    public boolean cracked(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.CRACKED_STONE_BRICKS, 2);
    }

    /** legacy mossy(). */
    public boolean mossy(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.MOSSY_STONE_BRICKS, 2);
    }

    /** legacy smalltiles(): the small-tile metatype stand-in. */
    public boolean smalltiles(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.STONE_BRICKS, 2);
    }

    /** legacy plain glowstone. */
    public boolean glowstone(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.GLOWSTONE, 2);
    }

    private static final net.minecraft.world.level.block.Block[] CONCRETES = {
        Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE,
        Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
        Blocks.PINK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE,
        Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE,
        Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE,
        Blocks.BLACK_CONCRETE};

    /** legacy colored(): concrete in the dungeon color. */
    public boolean colored(int lx, int ly, int lz) {
        return set(lx, ly, lz, CONCRETES[Math.floorMod(color, CONCRETES.length)], 2);
    }

    /** legacy air(). */
    public boolean air(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.AIR, 2);
    }

    /** legacy lamp(x, y, z, generateRedstoneBrick). */
    public boolean lamp(int lx, int ly, int lz, int generateRedstoneBrick) {
        if (generateRedstoneBrick != 0) redstoned(lx, ly + generateRedstoneBrick, lz);
        return set(lx, ly, lz, Blocks.REDSTONE_LAMP, 2);
    }

    /** legacy glassglow(): the glowing ceiling glass. */
    public boolean glowglass(int lx, int ly, int lz) {
        return set(lx, ly, lz, Blocks.SEA_LANTERN, 2);
    }

    public boolean set(int lx, int ly, int lz, BlockState state, int flags) {
        return level.setBlock(new BlockPos(x + lx, y + ly, z + lz), state, flags);
    }

    public boolean set(int lx, int ly, int lz, net.minecraft.world.level.block.Block block, int flags) {
        return set(lx, ly, lz, block.defaultBlockState(), flags);
    }

    public BlockPos pos(int lx, int ly, int lz) {
        return new BlockPos(x + lx, y + ly, z + lz);
    }
}
