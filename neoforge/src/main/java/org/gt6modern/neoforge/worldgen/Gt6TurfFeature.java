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
import org.gt6modern.core.worldgen.OverworldTurf;

/**
 * T127G task 10 (D097): NeoForge adapter for the legacy
 * {@code WorldgenTurf} pass ("swamp.turf", Loader_Worldgen.java L580,
 * WorldgenTurf.java L51-L75).
 *
 * <p>Legacy semantics carried over: the 1/32 chunk roll; the swamp biome
 * gate; the same 48x48 pit-shape footprint from {@code (minX-16, minZ-
 * 16)}; at most two plain-dirt cells per column between seaLevel+1 and
 * seaLevel-11 (legacy {@code tY > tLowerBound}, exclusive lower bound)
 * become peat, with the wood/gourd guard and rock pass-through of
 * {@link DecorColumnReplacement}. Legacy targets every {@code Blocks.dirt}
 * meta (dirt/coarse/podzol). The shared column scan lives in
 * {@link Gt6DecorColumnFeature} (ISSUE-183).</p>
 */
public final class Gt6TurfFeature extends Gt6DecorColumnFeature {
    @Override
    protected int chunkProbability() {
        return OverworldTurf.PROBABILITY;
    }

    @Override
    protected int upperOffset() {
        return OverworldTurf.UPPER_OFFSET;
    }

    @Override
    protected int lowerBoundY(int seaLevel) {
        // Legacy L60: tY > tLowerBound (exclusive lower bound).
        return seaLevel - OverworldTurf.LOWER_OFFSET + 1;
    }

    @Override
    protected int shapeOriginOffset() {
        return OverworldTurf.SHAPE_ORIGIN_OFFSET;
    }

    @Override
    protected boolean columnBiomeAllowed(Holder<Biome> biome) {
        return biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP));
    }

    @Override
    protected Block replacementBlock(WorldGenLevel level, ChunkPos chunk) {
        return org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            OverworldTurf.PEAT_BLOCK
        );
    }

    @Override
    protected DecorColumnReplacement.CellKind classify(
        WorldGenLevel level, BlockPos pos, Block peat
    ) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == peat) {
            return DecorColumnReplacement.CellKind.ALREADY_GENERATED;
        }
        if (block == Blocks.DIRT || block == Blocks.COARSE_DIRT
            || block == Blocks.PODZOL) {
            return DecorColumnReplacement.CellKind.TARGET;
        }
        if (state.isSolidRender(level, pos)) {
            return state.is(BlockTags.BASE_STONE_OVERWORLD)
                ? DecorColumnReplacement.CellKind.ROCK
                : DecorColumnReplacement.CellKind.OTHER_OPAQUE;
        }
        return DecorColumnReplacement.CellKind.NOT_OPAQUE;
    }
}
