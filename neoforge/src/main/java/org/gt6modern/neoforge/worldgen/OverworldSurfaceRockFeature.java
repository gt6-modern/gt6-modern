// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldSurfaceRocks;
import org.gt6modern.core.worldgen.SurfaceRockDefinition;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.core.worldgen.SurfaceRockPlacement;
import org.gt6modern.core.worldgen.SurfaceRockPlacementPlanner;
import org.gt6modern.neoforge.block.SurfaceRockBlock;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Current-chunk NeoForge adapter for the legacy Overworld surface-rock pass. */
public final class OverworldSurfaceRockFeature
    extends Feature<SurfaceRockFeatureConfiguration> {
    static final TagKey<Block> SURFACE_ROCK_GROUND = TagKey.create(
        Registries.BLOCK,
        ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "surface_rock_ground"
        )
    );
    static final TagKey<Biome> SURFACE_ROCK_ELIGIBLE = TagKey.create(
        Registries.BIOME,
        ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "surface_rock_eligible"
        )
    );

    public OverworldSurfaceRockFeature() {
        super(SurfaceRockFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<SurfaceRockFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!Level.OVERWORLD.equals(level.getLevel().dimension())) {
            return false;
        }

        ChunkPos chunk = new ChunkPos(context.origin());
        if (!chunkHasEligibleBiome(context, chunk)) {
            return false;
        }

        SurfaceRockFeatureConfiguration config = context.config();
        SurfaceRockDefinition definition = new SurfaceRockDefinition(
            OverworldSurfaceRocks.ID,
            config.amount(),
            config.probability()
        );
        ResourceLocation dimension = level.getLevel().dimension().location();
        NamespacedId dimensionId = new NamespacedId(
            dimension.getNamespace(),
            dimension.getPath()
        );
        var placements = SurfaceRockPlacementPlanner.plan(
            level.getSeed(),
            dimensionId,
            chunk.x,
            chunk.z,
            definition,
            (x, z) -> findPlacementY(level, x, z)
        );

        boolean placedAny = false;
        SurfaceRockBlock surfaceRock = Gt6Blocks.SURFACE_ROCK.get();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (SurfaceRockPlacement placement : placements) {
            target.set(placement.x(), placement.y(), placement.z());
            if (!level.ensureCanWrite(target)) {
                continue;
            }
            BlockState state = surfaceRock.stateForVariant(
                variantForPayload(placement.payload())
            );
            if (isReplaceableAbove(level.getBlockState(target))
                && state.canSurvive(level, target)
                && level.setBlock(target, state, Block.UPDATE_CLIENTS)) {
                placedAny = true;
            }
        }
        return placedAny;
    }

    static boolean isAllowedBiome(Holder<Biome> biome) {
        return biome.is(SURFACE_ROCK_ELIGIBLE);
    }

    static boolean isAllowedBiome(boolean eligible) {
        return eligible;
    }

    static int upperScanY(int heightmapY, int maximumBuildHeight) {
        return Math.min(maximumBuildHeight - 1, heightmapY - 1);
    }

    static int lowerScanY(int minimumBuildHeight, int seaLevel) {
        return Math.max(minimumBuildHeight, seaLevel - 1);
    }

    static ContactDecision classifyContact(
        BlockState state,
        BlockGetter level,
        BlockPos pos
    ) {
        return classifyContact(
            state,
            level,
            pos,
            state.is(BlockTags.LOGS),
            state.is(BlockTags.LEAVES)
        );
    }

    static ContactDecision classifyContact(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        boolean log,
        boolean leaves
    ) {
        if (state.is(Blocks.FARMLAND) || !state.getFluidState().isEmpty()) {
            return ContactDecision.STOP;
        }
        if (log || leaves || !state.isSolidRender(level, pos)) {
            return ContactDecision.SKIP;
        }
        return ContactDecision.CONTACT;
    }

    static boolean isReplaceableAbove(BlockState state) {
        return isReplaceableAbove(state, state.is(BlockTags.LEAVES));
    }

    static boolean isReplaceableAbove(BlockState state, boolean leaves) {
        return state.getFluidState().isEmpty()
            && (state.isAir() || state.canBeReplaced() || leaves);
    }

    static SurfaceRockVariant variantForPayload(SurfaceRockPayload payload) {
        return switch (payload) {
            case STONE_ROCK -> SurfaceRockVariant.STONE_ROCK;
            case FLINT -> SurfaceRockVariant.FLINT;
            case METEORIC_IRON_ROCK -> SurfaceRockVariant.METEORIC_IRON_ROCK;
            case METEORIC_IRON_RAW_ORE -> SurfaceRockVariant.METEORIC_IRON_RAW_ORE;
        };
    }

    static OptionalInt scanPlacementY(
        int upperBound,
        int lowerBound,
        int maximumBuildHeight,
        IntFunction<ContactDecision> contactAt,
        IntPredicate groundAt,
        IntPredicate replaceableAt
    ) {
        Objects.requireNonNull(contactAt, "contactAt");
        Objects.requireNonNull(groundAt, "groundAt");
        Objects.requireNonNull(replaceableAt, "replaceableAt");
        for (int y = upperBound; y >= lowerBound; y--) {
            switch (Objects.requireNonNull(contactAt.apply(y), "contact decision")) {
                case STOP -> {
                    return OptionalInt.empty();
                }
                case SKIP -> {
                    continue;
                }
                case CONTACT -> {
                    int placementY = y + 1;
                    if (!groundAt.test(y) || placementY >= maximumBuildHeight) {
                        return OptionalInt.empty();
                    }
                    return replaceableAt.test(placementY)
                        ? OptionalInt.of(placementY)
                        : OptionalInt.empty();
                }
            }
        }
        return OptionalInt.empty();
    }

    private static boolean chunkHasEligibleBiome(
        FeaturePlaceContext<SurfaceRockFeatureConfiguration> context,
        ChunkPos chunk
    ) {
        var serverLevel = context.level().getLevel();
        var biomeSource = context.chunkGenerator().getBiomeSource();
        var sampler = serverLevel.getChunkSource().randomState().sampler();
        int quartY = QuartPos.fromBlock(serverLevel.getSeaLevel() - 1);
        int minimumQuartX = QuartPos.fromBlock(chunk.getMinBlockX());
        int maximumQuartX = QuartPos.fromBlock(chunk.getMaxBlockX());
        int minimumQuartZ = QuartPos.fromBlock(chunk.getMinBlockZ());
        int maximumQuartZ = QuartPos.fromBlock(chunk.getMaxBlockZ());
        for (int quartX = minimumQuartX; quartX <= maximumQuartX; quartX++) {
            for (int quartZ = minimumQuartZ; quartZ <= maximumQuartZ; quartZ++) {
                if (isAllowedBiome(
                    biomeSource.getNoiseBiome(quartX, quartY, quartZ, sampler)
                )) {
                    return true;
                }
            }
        }
        return false;
    }

    private static OptionalInt findPlacementY(WorldGenLevel level, int x, int z) {
        int upperBound = upperScanY(
            level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z),
            level.getMaxBuildHeight()
        );
        int lowerBound = lowerScanY(level.getMinBuildHeight(), level.getSeaLevel());
        BlockPos.MutableBlockPos contact = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        return scanPlacementY(
            upperBound,
            lowerBound,
            level.getMaxBuildHeight(),
            y -> {
                contact.set(x, y, z);
                return classifyContact(level.getBlockState(contact), level, contact);
            },
            y -> {
                contact.set(x, y, z);
                return level.getBlockState(contact).is(SURFACE_ROCK_GROUND);
            },
            y -> {
                above.set(x, y, z);
                return isReplaceableAbove(level.getBlockState(above));
            }
        );
    }

    enum ContactDecision {
        STOP,
        SKIP,
        CONTACT
    }
}
