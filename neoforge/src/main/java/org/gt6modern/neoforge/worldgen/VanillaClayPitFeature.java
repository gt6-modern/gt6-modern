// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.worldgen.ClayPitCandidate;
import org.gt6modern.core.worldgen.ClayPitColumnScanner;
import org.gt6modern.core.worldgen.ClayPitShape;

/** Current-chunk replay adapter shared by the legacy vanilla and colored clay pits. */
public final class VanillaClayPitFeature extends Feature<ClayPitFeatureConfiguration> {
    static final int LEGACY_INITIAL_LAST_BLOCK_Y = 71;
    static final TagKey<Biome> CLAY_PIT_ELIGIBLE = TagKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "clay_pit_eligible")
    );

    public VanillaClayPitFeature() {
        super(ClayPitFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<ClayPitFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos currentChunk = new ChunkPos(context.origin());
        ClayPitFeatureConfiguration config = context.config();
        Block targetBlock = BuiltInRegistries.BLOCK.getOptional(config.targetBlock())
            .orElseThrow(() -> new IllegalArgumentException(
                "Unknown clay-pit target block: " + config.targetBlock()
            ));
        BlockState targetState = targetBlock.defaultBlockState();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        boolean selectedCandidate = false;

        for (ClayPitCandidate candidate : ClayPitCandidate.candidatesIntersectingChunk(
            currentChunk.x,
            currentChunk.z
        )) {
            if (!candidate.isSelected(
                level.getSeed(),
                config.chance(),
                config.divider(),
                config.selectionSalt()
            )
                || !isPlainsOrSavanna(context, candidate)) {
                continue;
            }

            selectedCandidate = true;
            int minimumX = Math.max(candidate.anchorBlockX(), currentChunk.getMinBlockX());
            int maximumX = Math.min(
                candidate.anchorBlockX() + ClayPitShape.SIZE - 1,
                currentChunk.getMaxBlockX()
            );
            int minimumZ = Math.max(candidate.anchorBlockZ(), currentChunk.getMinBlockZ());
            int maximumZ = Math.min(
                candidate.anchorBlockZ() + ClayPitShape.SIZE - 1,
                currentChunk.getMaxBlockZ()
            );
            for (int x = minimumX; x <= maximumX; x++) {
                for (int z = minimumZ; z <= maximumZ; z++) {
                    if (!ClayPitShape.contains(
                        x - candidate.anchorBlockX(),
                        z - candidate.anchorBlockZ()
                    )) {
                        continue;
                    }
                    placeColumn(level, config, targetState, target, x, z);
                }
            }
        }
        return selectedCandidate;
    }

    static boolean isAllowedBiome(Holder<Biome> biome) {
        return biome.is(CLAY_PIT_ELIGIBLE);
    }

    static boolean isAllowedBiome(boolean eligible) {
        return eligible;
    }

    static ClayPitColumnScanner.BlockKind classify(BlockState state) {
        return classify(state, Blocks.CLAY.defaultBlockState());
    }

    static ClayPitColumnScanner.BlockKind classify(BlockState state, BlockState targetState) {
        return classify(
            state,
            targetState,
            state.is(BlockTags.SAND),
            state.is(BlockTags.BASE_STONE_OVERWORLD)
        );
    }

    static ClayPitColumnScanner.BlockKind classify(
        BlockState state,
        BlockState targetState,
        boolean sand,
        boolean baseStoneOverworld
    ) {
        if (state.equals(targetState)) {
            return ClayPitColumnScanner.BlockKind.TARGET_CLAY;
        }
        if (state.is(Blocks.CLAY)) {
            return ClayPitColumnScanner.BlockKind.VANILLA_CLAY;
        }
        if (!state.canOcclude()
            || !Block.isShapeFullBlock(
                state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
            )) {
            return ClayPitColumnScanner.BlockKind.NON_SOLID;
        }
        if (state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT)
            || state.is(Blocks.PODZOL)) {
            return ClayPitColumnScanner.BlockKind.DIRT;
        }
        if (sand) {
            return ClayPitColumnScanner.BlockKind.SAND;
        }
        if (baseStoneOverworld || state.is(Blocks.GRAVEL)) {
            return ClayPitColumnScanner.BlockKind.ROCK_OR_GRAVEL;
        }
        return ClayPitColumnScanner.BlockKind.OTHER_SOLID;
    }

    static boolean protectsCoveredDirt(BlockState state) {
        return protectsCoveredDirt(
            state,
            state.is(BlockTags.LOGS),
            state.is(BlockTags.LEAVES)
        );
    }

    static boolean protectsCoveredDirt(BlockState state, boolean log, boolean leaves) {
        return log || leaves || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON);
    }

    private static boolean isPlainsOrSavanna(
        FeaturePlaceContext<ClayPitFeatureConfiguration> context,
        ClayPitCandidate candidate
    ) {
        var serverLevel = context.level().getLevel();
        Holder<Biome> biome = context.chunkGenerator().getBiomeSource().getNoiseBiome(
            QuartPos.fromBlock(candidate.centerBlockX()),
            QuartPos.fromBlock(serverLevel.getSeaLevel()),
            QuartPos.fromBlock(candidate.centerBlockZ()),
            serverLevel.getChunkSource().randomState().sampler()
        );
        return isAllowedBiome(biome);
    }

    private static void placeColumn(
        WorldGenLevel level,
        ClayPitFeatureConfiguration config,
        BlockState targetState,
        BlockPos.MutableBlockPos target,
        int x,
        int z
    ) {
        int upperBound = upperScanY(
            level.getMaxBuildHeight(),
            level.getSeaLevel(),
            config.upperSeaLevelOffset()
        );
        int lowerBound = lowerScanY(
            level.getMinBuildHeight(),
            level.getSeaLevel(),
            config.lowerSeaLevelOffset()
        );
        int generatedLayers = 0;

        target.set(x, clampBuildY(level, LEGACY_INITIAL_LAST_BLOCK_Y), z);
        BlockState above = level.getBlockState(target);
        for (int y = upperBound;
             y >= lowerBound && generatedLayers < config.maximumLayers();
             y--) {
            target.set(x, y, z);
            BlockState state = level.getBlockState(target);
            ClayPitColumnScanner.Decision decision = ClayPitColumnScanner.decide(
                classify(state, targetState),
                generatedLayers,
                protectsCoveredDirt(above)
            );
            switch (decision) {
                case COUNT_EXISTING -> generatedLayers++;
                case PLACE -> {
                    if (level.ensureCanWrite(target)) {
                        level.setBlock(
                            target,
                            targetState,
                            Block.UPDATE_CLIENTS
                        );
                    }
                    generatedLayers++;
                }
                case SKIP -> {
                }
                case STOP -> {
                    return;
                }
            }
            above = state;
        }
    }

    static int upperScanY(int maximumBuildHeight, int seaLevel, int upperSeaLevelOffset) {
        return Math.min(maximumBuildHeight - 1, highestWaterBlockY(seaLevel) + upperSeaLevelOffset);
    }

    static int lowerScanY(int minimumBuildHeight, int seaLevel, int lowerSeaLevelOffset) {
        return Math.max(minimumBuildHeight, highestWaterBlockY(seaLevel) - lowerSeaLevelOffset);
    }

    private static int highestWaterBlockY(int seaLevel) {
        return seaLevel - 1;
    }

    static int clampBuildY(WorldGenLevel level, int y) {
        return Math.max(level.getMinBuildHeight(), Math.min(level.getMaxBuildHeight() - 1, y));
    }
}
