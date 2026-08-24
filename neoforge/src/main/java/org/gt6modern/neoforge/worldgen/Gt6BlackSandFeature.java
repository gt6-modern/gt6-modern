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
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.ClayPitShape;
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
 * rock pass-through of {@link DecorColumnReplacement}.</p>
 *
 * <p>Intentional differences (D097): the {@code checkForMajorWorldgen}
 * yield is an empty set (no GT structures exist yet); the legacy GT
 * gravel/sand-hosted ore-block targets have no modern counterparts (the
 * modern ore blocks are stone/deepslate-hosted) and are dropped from the
 * target set.</p>
 */
public final class Gt6BlackSandFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6BlackSandFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        if (context.random().nextInt(OverworldBlackSand.PROBABILITY) != 0) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int seaLevel = level.getSeaLevel();
        int upperY = seaLevel + OverworldBlackSand.UPPER_OFFSET;
        int lowerY = seaLevel - OverworldBlackSand.LOWER_OFFSET;
        StoneLayerNoise noise = new StoneLayerNoise(level.getSeed(), 0);
        int variant = noise.index(
            chunk.getMinBlockX() / 4, 360, chunk.getMinBlockZ() / 4,
            OverworldBlackSand.SAND_VARIANTS.size()
        );
        Block sand = org.gt6modern.neoforge.registration.Gt6Blocks.decorBlock(
            OverworldBlackSand.SAND_VARIANTS.get(variant)
        );
        if (sand == null) {
            return false;
        }
        BlockState sandState = sand.defaultBlockState();
        int originX = chunk.getMinBlockX() - OverworldBlackSand.SHAPE_ORIGIN_OFFSET;
        int originZ = chunk.getMinBlockZ() - OverworldBlackSand.SHAPE_ORIGIN_OFFSET;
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
                // Legacy L53-L57: exclude ocean/beach and swamp chunks;
                // require a river member.
                if (biome.is(DecorBiomeTags.of(DecorBiomeGroup.OCEAN_BEACH))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))
                    || !biome.is(DecorBiomeTags.of(DecorBiomeGroup.RIVER))) {
                    continue;
                }
                // Classify the column top-first (upperY inclusive down to
                // lowerY inclusive: 14 cells).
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
                    kinds[k] = classify(level, target, sand);
                }
                for (int k : DecorColumnReplacement.plan(kinds, aboveWoodOrGourd)) {
                    target.set(x, upperY - k, z);
                    if (level.ensureCanWrite(target)
                        && level.setBlock(target, sandState, Block.UPDATE_CLIENTS)) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }

    private static DecorColumnReplacement.CellKind classify(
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
