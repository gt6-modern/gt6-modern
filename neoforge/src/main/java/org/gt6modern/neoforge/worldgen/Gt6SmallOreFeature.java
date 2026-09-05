// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Optional;
import java.util.Random;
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
import org.gt6modern.core.worldgen.WorldgenHashing;
import org.gt6modern.core.worldgen.SmallOreCatalog;
import org.gt6modern.core.worldgen.WorldgenLocation;

/**
 * NeoForge placement adapter for the pure GT6 small-ore model (D092).
 *
 * <p>Legacy semantics carried over (WorldgenOresSmall.java L59-63): every
 * matching chunk generates {@code max(1, amount/2 + rnd(1+amount)/2)} single
 * small-ore blocks per definition at uniform random positions inside the
 * catalog Y band, in registration order from one shared
 * chunk-coordinate-derived roll stream. The D092 Overworld catalog stores
 * remapped bands; D099's Nether catalog stores the legacy Y values verbatim.
 * Small ores have no probability gate, no weight competition and no grid —
 * they are the early-game acquisition path. Blocks resolve host-aware through
 * the catalog-owned stone/deepslate carriers and the exact vanilla Gravel,
 * Sand, Netherrack and End Stone alternate lanes. Eligibility stays derived
 * from the reviewed catalogs; air, tags, Red Sand, Sandstone, Basalt,
 * Blackstone and wrong catalog-host combinations are skipped.</p>
 */
public final class Gt6SmallOreFeature extends Feature<Gt6SmallOreFeatureConfiguration> {

    private final Function<ResourceLocation, Optional<SmallOreCatalog>> catalogSource;
    private final OreBlockResolver blockResolver;

    public Gt6SmallOreFeature() {
        this(Gt6SmallOreCatalogs::find, OreBlockResolver.createDefault());
    }

    Gt6SmallOreFeature(
        Function<ResourceLocation, Optional<SmallOreCatalog>> catalogSource,
        OreBlockResolver blockResolver
    ) {
        super(Gt6SmallOreFeatureConfiguration.CODEC);
        this.catalogSource = catalogSource;
        this.blockResolver = blockResolver;
    }

    @Override
    public boolean place(FeaturePlaceContext<Gt6SmallOreFeatureConfiguration> context) {
        SmallOreCatalog catalog = catalogSource.apply(context.config().catalog())
            .orElse(null);
        if (catalog == null || catalog.definitions().isEmpty()) {
            return false;
        }
        if (!catalog.isBiomeAgnostic()) {
            throw new IllegalStateException(
                "GT6 small-ore features cannot safely evaluate biome-scoped catalogs yet"
            );
        }

        WorldGenLevel level = context.level();
        ServerLevel serverLevel = level.getLevel();
        ChunkPos chunk = new ChunkPos(context.origin());
        BlockPos biomeSample = new BlockPos(
            chunk.getMinBlockX() + 8,
            level.getSeaLevel(),
            chunk.getMinBlockZ() + 8
        );
        WorldgenLocation location = WorldgenLocationAdapter.from(level, biomeSample);

        Random random = new Random(chunkSeed(
            level.getSeed(),
            WorldgenLocationAdapter.adapt(serverLevel.dimension().location()),
            WorldgenLocationAdapter.adapt(context.config().catalog()),
            chunk.x,
            chunk.z
        ));
        boolean[] placed = {false};
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        catalog.plan(location, random::nextInt).forEach(position -> {
            target.set(
                chunk.getMinBlockX() + position.localX(),
                position.y(),
                chunk.getMinBlockZ() + position.localZ()
            );
            if (!level.ensureCanWrite(target)) {
                return;
            }
            blockResolver.resolveSmall(
                position.definition().primaryMaterial(),
                level.getBlockState(target)
            ).ifPresent(blockState -> {
                if (level.setBlock(target, blockState, Block.UPDATE_CLIENTS)) {
                    placed[0] = true;
                }
            });
        });
        return placed[0];
    }

    private static long chunkSeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId catalogId,
        int chunkX,
        int chunkZ
    ) {
        long seed = WorldgenHashing.mix64(worldSeed ^ WorldgenHashing.stableIdHash(dimensionId));
        seed = WorldgenHashing.mix64(seed ^ Long.rotateLeft(WorldgenHashing.stableIdHash(catalogId), 23));
        seed = WorldgenHashing.mix64(seed ^ (long) chunkX * 0x632b_e59b_d9b4_e019L);
        return WorldgenHashing.mix64(seed ^ (long) chunkZ * 0x9e37_79b9_7f4a_7c15L);
    }
}
