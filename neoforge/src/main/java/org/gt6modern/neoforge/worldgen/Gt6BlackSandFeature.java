// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.DecorBiomeGroup;
import org.gt6modern.core.worldgen.DecorColumnReplacement;
import org.gt6modern.core.worldgen.OverworldBlackSand;
import org.gt6modern.core.worldgen.StoneLayerNoise;

/**
 * T127G task 10 (D097): NeoForge adapter for the legacy
 * {@code WorldgenBlackSand} pass ("river.magnetite",
 * Loader_Worldgen.java L579, WorldgenBlackSand.java L51-L90).
 *
 * <p>Legacy semantics carried over: the 1/64 chunk roll; the biome gate
 * (river-tagged and not ocean-beach/swamp-tagged - evaluated per column
 * biome, the legacy chunk biome-name set collapsed to the column); the
 * 48x48 {@code WorldgenPit.SHAPE} footprint from {@code (minX-16, minZ-
 * 16)}; per column at most two replacements between seaLevel-12 and
 * seaLevel+1 of dirt (not coarse)/gravel/sand/clay with the noise-selected
 * GT sand variant ({@code NoiseGenerator(minX/4, 360, minZ/4, 3)} via the
 * bit-identical {@link StoneLayerNoise}); the wood/gourd guard and the
 * rock pass-through of {@link DecorColumnReplacement}. The shared column
 * scan lives in {@link Gt6DecorColumnFeature} (ISSUE-183).</p>
 *
 * <p>Intentional differences (D097): the {@code checkForMajorWorldgen}
 * yield is an empty set (no GT structures exist yet); the legacy GT
 * gravel/sand-hosted ore-block targets have no modern counterparts (the
 * modern ore blocks are stone/deepslate-hosted) and are dropped from the
 * target set.</p>
 */
public final class Gt6BlackSandFeature extends Gt6DecorColumnFeature {
    @Override
    protected int chunkProbability() {
        return OverworldBlackSand.PROBABILITY;
    }

    @Override
    protected int upperOffset() {
        return OverworldBlackSand.UPPER_OFFSET;
    }

    @Override
    protected int lowerBoundY(int seaLevel) {
        return seaLevel - OverworldBlackSand.LOWER_OFFSET;
    }

    @Override
    protected int shapeOriginOffset() {
        return OverworldBlackSand.SHAPE_ORIGIN_OFFSET;
    }

    @Override
    protected boolean columnBiomeAllowed(Holder<Biome> biome) {
        // Legacy L53-L57: exclude ocean/beach and swamp chunks;
        // require a river member.
        return !biome.is(DecorBiomeTags.of(DecorBiomeGroup.OCEAN_BEACH))
            && !biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))
            && biome.is(DecorBiomeTags.of(DecorBiomeGroup.RIVER));
    }

    @Override
    protected Block replacementBlock(WorldGenLevel level, ChunkPos chunk) {
        StoneLayerNoise noise = new StoneLayerNoise(level.getSeed(), 0);
        int variant = noise.index(
            chunk.getMinBlockX() / 4, 360, chunk.getMinBlockZ() / 4,
            OverworldBlackSand.SAND_VARIANTS.size()
        );
        return org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            OverworldBlackSand.SAND_VARIANTS.get(variant)
        );
    }

    @Override
    protected DecorColumnReplacement.CellKind classify(
        WorldGenLevel level, BlockPos pos, Block sand
    ) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == sand) {
            return DecorColumnReplacement.CellKind.ALREADY_GENERATED;
        }
        if (isReplaceableTarget(block)) {
            return DecorColumnReplacement.CellKind.TARGET;
        }
        if (state.isSolidRender(level, pos)) {
            // Legacy Material.rock pass-through family: the vanilla stone
            // family and the GT stone-layer blocks.
            return state.is(BlockTags.BASE_STONE_OVERWORLD) || isStoneLayerBlock(state)
                ? DecorColumnReplacement.CellKind.ROCK
                : DecorColumnReplacement.CellKind.OTHER_OPAQUE;
        }
        return DecorColumnReplacement.CellKind.NOT_OPAQUE;
    }

    /**
     * Legacy L78: dirt with meta&lt;2 (not coarse dirt), gravel, sand,
     * clay (the GT gravel/sand-hosted ore blocks have no modern
     * counterpart, D097).
     */
    private static boolean isReplaceableTarget(Block block) {
        return block == Blocks.DIRT || block == Blocks.COARSE_DIRT
            || block == Blocks.GRAVEL
            || block == Blocks.SAND || block == Blocks.CLAY;
    }

    private static boolean isStoneLayerBlock(BlockState state) {
        return org.gt6modern.neoforge.registration.Gt6Blocks.stoneLayerBlocks()
            .values().stream().anyMatch(supplier -> supplier.get() == state.getBlock());
    }
}
