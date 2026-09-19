// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.ClayPitShape;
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
 * meta (dirt/coarse/podzol).</p>
 */
public final class Gt6TurfFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6TurfFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        if (context.random().nextInt(OverworldTurf.PROBABILITY) != 0) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int seaLevel = level.getSeaLevel();
        int upperY = seaLevel + OverworldTurf.UPPER_OFFSET;
        // Legacy L60: tY > tLowerBound (exclusive lower bound).
        int lowerY = seaLevel - OverworldTurf.LOWER_OFFSET + 1;
        Block peat = org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            OverworldTurf.PEAT_BLOCK
        );
        if (peat == null) {
            return false;
        }
        BlockState peatState = peat.defaultBlockState();
        int originX = chunk.getMinBlockX() - OverworldTurf.SHAPE_ORIGIN_OFFSET;
        int originZ = chunk.getMinBlockZ() - OverworldTurf.SHAPE_ORIGIN_OFFSET;
        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int i = 0; i < ClayPitShape.SIZE; i++) {
            for (int j = 0; j < ClayPitShape.SIZE; j++) {
                if (!ClayPitShape.contains(i, j)) {
                    continue;
                }
                int x = originX + i;
                int z = originZ + j;
                // Modern feature chunks may only touch their own cells
                // (see the black-sand note, D097).
                if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX()
                    || z < chunk.getMinBlockZ() || z > chunk.getMaxBlockZ()) {
                    continue;
                }
                Holder<Biome> biome = level.getBiome(new BlockPos(x, upperY, z));
                if (!biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))) {
                    continue;
                }
                int cells = upperY - lowerY + 1;
                DecorColumnReplacement.CellKind[] kinds =
                    new DecorColumnReplacement.CellKind[cells];
                BlockState above = level.getBlockState(target.set(x, upperY + 1, z));
                boolean aboveWoodOrGourd = above.is(BlockTags.LOGS)
                    || above.is(Blocks.PUMPKIN) || above.is(Blocks.MELON);
                for (int k = 0; k < cells; k++) {
                    target.set(x, upperY - k, z);
                    kinds[k] = classify(level, target, peat);
                }
                for (int k : DecorColumnReplacement.plan(kinds, aboveWoodOrGourd)) {
                    target.set(x, upperY - k, z);
                    if (level.ensureCanWrite(target)
                        && level.setBlock(target, peatState, Block.UPDATE_CLIENTS)) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }

    private static DecorColumnReplacement.CellKind classify(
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
