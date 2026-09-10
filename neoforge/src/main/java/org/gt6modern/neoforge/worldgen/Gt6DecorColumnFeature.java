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
import org.gt6modern.core.worldgen.DecorColumnReplacement;

/**
 * ISSUE-183: the shared column-scan skeleton of the two legacy decor-column
 * passes ({@link Gt6BlackSandFeature} "river.magnetite" and
 * {@link Gt6TurfFeature} "swamp.turf", D097).
 *
 * <p>The skeleton is the verbatim union of the two former private copies:
 * the overworld dimension guard; the 1/N chunk roll; the 48x48
 * {@code WorldgenPit.SHAPE} footprint from {@code (minX-shapeOriginOffset,
 * minZ-shapeOriginOffset)}; the modern own-cells-only chunk guard (D097);
 * the per-column biome gate; the top-first column classification window;
 * and the {@link DecorColumnReplacement#plan} write-back. Everything that
 * differs between the passes is an abstract hook.</p>
 *
 * <p>Subclasses keep only their pass configuration and the classification
 * differences (target sets, rock families, replacement block resolution).</p>
 */
public abstract class Gt6DecorColumnFeature extends Feature<NoneFeatureConfiguration> {
    protected Gt6DecorColumnFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The 1/N chunk roll denominator (WorldgenBlackSand L52 / WorldgenTurf L52). */
    protected abstract int chunkProbability();

    /** The inclusive upper bound offset above sea level (both: seaLevel+1). */
    protected abstract int upperOffset();

    /** The inclusive lower bound Y of the column window. */
    protected abstract int lowerBoundY(int seaLevel);

    /** The footprint origin offset from the chunk corner (both: 16). */
    protected abstract int shapeOriginOffset();

    /** The per-column biome gate: {@code true} processes the column. */
    protected abstract boolean columnBiomeAllowed(Holder<Biome> biome);

    /**
     * The replacement block of this pass (GT sand variant by chunk noise /
     * peat). {@code null} aborts the feature before any write.
     */
    protected abstract Block replacementBlock(WorldGenLevel level, ChunkPos chunk);

    /**
     * Classifies one column cell (target set, already-generated and rock
     * family differences live in the subclasses).
     */
    protected abstract DecorColumnReplacement.CellKind classify(
        WorldGenLevel level, BlockPos pos, Block replacement
    );

    /** The shared column-scan skeleton (final: subclasses only hook). */
    @Override
    public final boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        if (context.random().nextInt(chunkProbability()) != 0) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int seaLevel = level.getSeaLevel();
        int upperY = seaLevel + upperOffset();
        int lowerY = lowerBoundY(seaLevel);
        Block replacement = replacementBlock(level, chunk);
        if (replacement == null) {
            return false;
        }
        BlockState replacementState = replacement.defaultBlockState();
        int originX = chunk.getMinBlockX() - shapeOriginOffset();
        int originZ = chunk.getMinBlockZ() - shapeOriginOffset();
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
                // (the legacy pass wrote across chunk borders through the
                // world; each chunk now claims the intersection of the
                // 48x48 footprint with itself, D097).
                if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX()
                    || z < chunk.getMinBlockZ() || z > chunk.getMaxBlockZ()) {
                    continue;
                }
                Holder<Biome> biome = level.getBiome(new BlockPos(x, upperY, z));
                if (!columnBiomeAllowed(biome)) {
                    continue;
                }
                // Classify the column top-first (upperY inclusive down to
                // lowerY inclusive).
                int cells = upperY - lowerY + 1;
                DecorColumnReplacement.CellKind[] kinds =
                    new DecorColumnReplacement.CellKind[cells];
                BlockState above = level.getBlockState(
                    target.set(x, upperY + 1, z)
                );
                boolean aboveWoodOrGourd = above.is(BlockTags.LOGS)
                    || above.is(Blocks.PUMPKIN) || above.is(Blocks.MELON);
                for (int k = 0; k < cells; k++) {
                    target.set(x, upperY - k, z);
                    kinds[k] = classify(level, target, replacement);
                }
                for (int k : DecorColumnReplacement.plan(kinds, aboveWoodOrGourd)) {
                    target.set(x, upperY - k, z);
                    if (level.ensureCanWrite(target)
                        && level.setBlock(target, replacementState, Block.UPDATE_CLIENTS)) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }
}
