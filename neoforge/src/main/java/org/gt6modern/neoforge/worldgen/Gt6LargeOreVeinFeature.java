// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Comparator;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.OreVeinPlacement;
import org.gt6modern.core.worldgen.OreVeinPlacementPlanner;
import org.gt6modern.core.worldgen.OreVeinRegion;
import org.gt6modern.core.worldgen.WorldgenLocation;

/** NeoForge block-placement adapter for the pure GT6 large-vein model. */
public final class Gt6LargeOreVeinFeature extends Feature<Gt6OreVeinFeatureConfiguration> {
    private final Function<ResourceLocation, Optional<OreVeinCatalog>> catalogSource;
    private final OreBlockResolver blockResolver;

    public Gt6LargeOreVeinFeature() {
        this(Gt6OreVeinCatalogs::find, OreBlockResolver.createDefault());
    }

    Gt6LargeOreVeinFeature(
        Function<ResourceLocation, Optional<OreVeinCatalog>> catalogSource,
        OreBlockResolver blockResolver
    ) {
        super(Gt6OreVeinFeatureConfiguration.CODEC);
        this.catalogSource = catalogSource;
        this.blockResolver = blockResolver;
    }

    @Override
    public boolean place(FeaturePlaceContext<Gt6OreVeinFeatureConfiguration> context) {
        OreVeinCatalog catalog = catalogSource.apply(context.config().catalog()).orElse(null);
        if (catalog == null || catalog.definitions().isEmpty()) {
            return false;
        }
        if (!catalog.isBiomeAgnostic()) {
            throw new IllegalStateException(
                "GT6 ore-vein features cannot safely evaluate biome-scoped catalogs yet"
            );
        }

        WorldGenLevel level = context.level();
        ServerLevel serverLevel = level.getLevel();
        ChunkPos currentChunk = new ChunkPos(context.origin());
        BlockPos localBiomeSample = new BlockPos(
            currentChunk.getMinBlockX() + 8,
            level.getSeaLevel(),
            currentChunk.getMinBlockZ() + 8
        );
        WorldgenLocation location = WorldgenLocationAdapter.from(level, localBiomeSample);
        BlockPos spawn = serverLevel.getSharedSpawnPos();
        int maximumSize = catalog.definitions().stream()
            .map(definition -> definition.horizontalSizeBlocks())
            .max(Comparator.naturalOrder())
            .orElseThrow();
        NamespacedId dimensionId = WorldgenLocationAdapter.adapt(
            serverLevel.dimension().location()
        );
        NamespacedId catalogId = WorldgenLocationAdapter.adapt(context.config().catalog());
        boolean[] placed = {false};

        for (OreVeinRegion region : OreVeinRegion.candidatesIntersectingChunk(
            currentChunk.x,
            currentChunk.z,
            maximumSize,
            context.config().gridSpacingChunks()
        )) {
            Optional<OreVeinPlacement> planned = OreVeinPlacementPlanner.plan(
                level.getSeed(),
                dimensionId,
                catalogId,
                region,
                catalog,
                location,
                context.config().gridSpacingChunks(),
                spawn.getX(),
                spawn.getZ()
            );
            if (planned.isEmpty() || !planned.get().intersectsChunk(
                currentChunk.x,
                currentChunk.z
            )) {
                continue;
            }

            BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
            if (serverLevel.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
                placed[0] |= LargeOreVeinIndicators.place(level, planned.get(), currentChunk);
            }
            planned.get().forEachAttemptInChunk(
                currentChunk.x,
                currentChunk.z,
                level.getMinBuildHeight(),
                level.getMaxBuildHeight(),
                (x, y, z, material) -> {
                    target.set(x, y, z);
                    if (!level.ensureCanWrite(target)) {
                        return;
                    }
                    blockResolver.resolve(material, level.getBlockState(target)).ifPresent(
                        blockState -> {
                            if (level.setBlock(target, blockState, Block.UPDATE_CLIENTS)) {
                                placed[0] = true;
                            }
                        }
                    );
                }
            );
        }
        return placed[0];
    }
}
