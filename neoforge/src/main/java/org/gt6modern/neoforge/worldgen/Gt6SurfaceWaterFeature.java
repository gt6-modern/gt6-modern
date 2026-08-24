// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.worldgen.DecorBiomeGroup;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;
import org.gt6modern.core.worldgen.SurfaceWaterColumnPlanner;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 10 (D097): NeoForge adapter for the legacy
 * WorldgenOcean/WorldgenRiver/WorldgenSwamp surface-water passes
 * (Loader_Worldgen.java L576-L578).
 *
 * <p>Legacy semantics carried over: every column of the chunk is scanned
 * from the water level down; the first opaque cube stops the scan; every
 * water cell above it becomes the pass's GT fluid block (the pure column
 * decision is {@link SurfaceWaterColumnPlanner}). The Y anchor is the
 * modern sea level ({@code WorldGenLevel#getSeaLevel()}, 63) instead of
 * the legacy hardcoded 62 (D097 Y-semantics rule). The swamp pass
 * additionally accepts cells that are already GT surface water when the
 * column biome is swamp-tagged (legacy {@code BlockWaterlike} branch,
 * WorldgenSwamp.java L59), letting swamp water overwrite river/ocean
 * water - the three biome modifiers sort ocean &lt; river &lt; swamp by
 * id, mirroring the legacy registration-order contract.</p>
 *
 * <p>Intentional difference (D097): the legacy first-cell placement gate
 * ({@code BlockOcean.PLACEMENT_ALLOWED} + world {@code setBlock} vs the
 * direct storage writes of the remaining cells) collapses to plain
 * {@code setBlock(flag 2)} calls for every cell - the gate was a 1.7.10
 * flow-tick guard, not a semantic filter; the not-yet-replaced water is
 * identical either way.</p>
 */
public final class Gt6SurfaceWaterFeature
        extends Feature<SurfaceWaterFeatureConfiguration> {

    public Gt6SurfaceWaterFeature() {
        super(SurfaceWaterFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<SurfaceWaterFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        OverworldSurfaceWaters.Kind kind = context.config().kind();
        Block waterBlock = Gt6Blocks.surfaceWaterBlock(kind.blockId());
        if (waterBlock == null) {
            return false;
        }
        BlockState waterState = waterBlock.defaultBlockState();
        ChunkPos chunk = new ChunkPos(context.origin());
        int seaLevel = level.getSeaLevel();
        int minY = Math.max(level.getMinBuildHeight(), 1);
        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int x = chunk.getMinBlockX() + localX;
                int z = chunk.getMinBlockZ() + localZ;
                // Classify the column top-first exactly like the legacy
                // scan (water level down to Y1).
                int cells = seaLevel - minY + 1;
                SurfaceWaterColumnPlanner.CellKind[] kinds =
                    new SurfaceWaterColumnPlanner.CellKind[cells];
                for (int i = 0; i < cells; i++) {
                    int y = seaLevel - i;
                    target.set(x, y, z);
                    kinds[i] = classify(level, target, kind, level.getBiome(target));
                }
                for (int i : SurfaceWaterColumnPlanner.plan(kinds)) {
                    target.set(x, seaLevel - i, z);
                    if (level.ensureCanWrite(target)
                        && level.setBlock(target, waterState, Block.UPDATE_CLIENTS)) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }

    /**
     * One cell's classification. The swamp pass treats GT surface water
     * (its own and the other passes' blocks) as water in swamp-tagged
     * columns - the legacy {@code BlockWaterlike} acceptance.
     */
    private static SurfaceWaterColumnPlanner.CellKind classify(
        WorldGenLevel level, BlockPos pos,
        OverworldSurfaceWaters.Kind kind, Holder<Biome> biome
    ) {
        BlockState state = level.getBlockState(pos);
        if (state.isSolidRender(level, pos)) {
            return SurfaceWaterColumnPlanner.CellKind.OPAQUE;
        }
        if (isWaterFamily(state, kind, biome, level)) {
            return SurfaceWaterColumnPlanner.CellKind.WATER;
        }
        return SurfaceWaterColumnPlanner.CellKind.OTHER;
    }

    private static boolean isWaterFamily(
        BlockState state, OverworldSurfaceWaters.Kind kind,
        Holder<Biome> biome, WorldGenLevel level
    ) {
        if (state.getBlock() == Blocks.WATER) {
            return true;
        }
        if (kind == OverworldSurfaceWaters.Kind.SWAMP
            && isGtSurfaceWater(state)
            && biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))) {
            return true;
        }
        return false;
    }

    private static boolean isGtSurfaceWater(BlockState state) {
        for (OverworldSurfaceWaters.Kind pass : OverworldSurfaceWaters.PASSES) {
            Block block = Gt6Blocks.surfaceWaterBlock(pass.blockId());
            if (block != null && state.getBlock() == block) {
                return true;
            }
        }
        return false;
    }
}
