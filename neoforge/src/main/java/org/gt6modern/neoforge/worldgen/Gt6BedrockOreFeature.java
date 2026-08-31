// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.BedrockOreCatalog;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.BedrockOrePlacementPlanner;
import org.gt6modern.core.worldgen.NetherWorldgenSemantics;
import org.gt6modern.core.worldgen.WorldgenLocation;

/**
 * NeoForge placement adapter for the pure GT6 bedrock-ore model (D091).
 *
 * <p>Legacy semantics carried over: per-chunk independent 1-in-N rolls in
 * catalog order, the "requires existing bedrock" gate at the chunk center of
 * the floor layer, and the muffin-blob block positions planned roll-for-roll
 * by the core planner. The two unminable floor-block kinds preserve their
 * winning material in a generated-only BlockEntity; extraction machines remain
 * outside this adapter. The indicator rocks (no modern multi-tile surface
 * decoration yet) remain deferred. The bedrock-indicator flower batch resolves
 * each legacy FlowersA/B metadata pair to a stable generated-only plant and
 * continues the winner's placement RNG into the three legacy surface rings.
 * Since D092 the small-ore positions (muffin scatter + upward trails) place
 * through the host-aware small-ore family; the
 * extractable muffin ORE positions resolve through the dimension-specific
 * host at the target (deepslate in the Overworld, Netherrack in the Nether).</p>
 */
public final class Gt6BedrockOreFeature extends Feature<Gt6BedrockOreFeatureConfiguration> {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;

    private final Function<ResourceLocation, Optional<BedrockOreCatalog>> catalogSource;
    private final OreBlockResolver blockResolver;

    public Gt6BedrockOreFeature() {
        this(Gt6BedrockOreCatalogs::find, OreBlockResolver.createDefault());
    }

    Gt6BedrockOreFeature(
        Function<ResourceLocation, Optional<BedrockOreCatalog>> catalogSource,
        OreBlockResolver blockResolver
    ) {
        super(Gt6BedrockOreFeatureConfiguration.CODEC);
        this.catalogSource = catalogSource;
        this.blockResolver = blockResolver;
    }

    @Override
    public boolean place(FeaturePlaceContext<Gt6BedrockOreFeatureConfiguration> context) {
        BedrockOreCatalog catalog = catalogSource.apply(context.config().catalog())
            .orElse(null);
        if (catalog == null || catalog.definitions().isEmpty()) {
            return false;
        }
        if (!catalog.isBiomeAgnostic()) {
            throw new IllegalStateException(
                "GT6 bedrock-ore features cannot safely evaluate biome-scoped catalogs yet"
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

        // Legacy gate (WorldgenOresBedrock.java L183-185): the deposit requires
        // an existing bedrock block at the chunk center of the floor layer.
        int floorY = floorAnchorY(level.getMinBuildHeight());
        BlockPos floorCenter = new BlockPos(
            chunk.getMinBlockX() + 8, floorY, chunk.getMinBlockZ() + 8
        );
        if (!isFloorHost(level.getBlockState(floorCenter))) {
            return false;
        }

        Random random = new Random(chunkSeed(
            level.getSeed(),
            WorldgenLocationAdapter.adapt(serverLevel.dimension().location()),
            WorldgenLocationAdapter.adapt(context.config().catalog()),
            chunk.x,
            chunk.z
        ));
        // T127G-W-I2 (D100): legacy trails walk up to WD.waterLevel, which is
        // Y=31 in the skyless Nether (WD.java L429-L430) - the 1.7.10 lava
        // sea surface. 1.21.1's getSeaLevel() carries no Nether definition,
        // so the Nether reads the explicit D100 constant instead. The floor
        // anchor stays minBuildHeight (the Nether bedrock floor; the y127
        // ceiling never participates, matching legacy generateVein).
        int trailWaterLevel = trailWaterLevel(
            serverLevel.dimension(), level.getSeaLevel()
        );
        java.util.List<BedrockOreDefinition> winners = catalog.roll(
            location, random::nextInt
        );
        boolean[] placed = {false};
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (BedrockOreDefinition winner : winners) {
            BedrockOrePlacementPlanner.plan(
                winner, floorY, trailWaterLevel, random::nextInt
            ).blocks().forEach(block -> {
                // Floor blocks replace only bedrock or a sibling floor block;
                // ORE and SMALL_ORE resolve against their dimension host.
                boolean floor = block.kind()
                    == BedrockOrePlacementPlanner.BlockKind.FLOOR_LARGE
                    || block.kind() == BedrockOrePlacementPlanner.BlockKind.FLOOR_SMALL;
                boolean small = block.kind() == BedrockOrePlacementPlanner.BlockKind.SMALL_ORE;
                if (!floor && !small
                        && block.kind() != BedrockOrePlacementPlanner.BlockKind.ORE) {
                    return;
                }
                target.set(
                    chunk.getMinBlockX() + block.localX(),
                    block.y(),
                    chunk.getMinBlockZ() + block.localZ()
                );
                if (!level.ensureCanWrite(target)) {
                    return;
                }
                if (floor) {
                    boolean floorSmall = block.kind()
                        == BedrockOrePlacementPlanner.BlockKind.FLOOR_SMALL;
                    if (placeFloorBlock(level, target, floorSmall, winner)) {
                        placed[0] = true;
                    }
                    return;
                }
                java.util.Optional<net.minecraft.world.level.block.state.BlockState> state =
                    small
                        ? blockResolver.resolveSmall(
                            winner.primaryMaterial(), level.getBlockState(target)
                        )
                        : blockResolver.resolve(
                            winner.primaryMaterial(), level.getBlockState(target)
                        );
                state.ifPresent(blockState -> {
                    if (level.setBlock(target, blockState, Block.UPDATE_CLIENTS)) {
                        placed[0] = true;
                    }
                });
            });
            if (placeIndicatorFlowers(winner, (flower, indicatorRocks) ->
                BedrockIndicatorFlowerPlacement.place(
                    level, chunk, serverLevel.dimension(), flower,
                    indicatorRocks, random
                )
            )) {
                placed[0] = true;
            }
        }
        return placed[0];
    }

    static int floorAnchorY(int minimumBuildHeight) {
        return minimumBuildHeight;
    }

    static int trailWaterLevel(ResourceKey<Level> dimension, int seaLevel) {
        return Level.NETHER.equals(dimension)
            ? NetherWorldgenSemantics.WATER_LEVEL
            : seaLevel;
    }

    static boolean placeIndicatorFlowers(
        BedrockOreDefinition winner,
        IndicatorFlowerPlacer placer
    ) {
        return placer.place(
            winner.indicatorFlower(), winner.indicatorRocks()
        ) > 0;
    }

    @FunctionalInterface
    interface IndicatorFlowerPlacer {
        int place(
            BedrockOreDefinition.IndicatorFlower flower,
            boolean indicatorRocks
        );
    }

    /** Legacy L185 accepts vanilla bedrock and either already-placed floor kind. */
    static boolean isFloorHost(BlockState state) {
        return state.is(Blocks.BEDROCK)
            || org.gt6modern.neoforge.registration.Gt6Blocks.isBedrockOreFloor(
                state.getBlock()
            );
    }

    private static boolean placeFloorBlock(
        WorldGenLevel level,
        BlockPos pos,
        boolean small,
        BedrockOreDefinition definition
    ) {
        BlockState floorState = org.gt6modern.neoforge.registration.Gt6Blocks
            .bedrockOreFloorBlock(small).defaultBlockState();
        return placeFloorBlock(new FloorWorldAccess() {
            @Override
            public BlockState blockState() {
                return level.getBlockState(pos);
            }

            @Override
            public boolean setBlock(BlockState state) {
                return level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }

            @Override
            public BedrockOreFloorBlockEntity blockEntity() {
                return level.getBlockEntity(pos) instanceof BedrockOreFloorBlockEntity floor
                    ? floor
                    : null;
            }
        }, floorState, definition);
    }

    /** Atomic host replacement: unavailable floor state restores the prior host. */
    static boolean placeFloorBlock(
        FloorWorldAccess access,
        BlockState floorState,
        BedrockOreDefinition definition
    ) {
        BlockState original = access.blockState();
        if (!isFloorHost(original)) {
            return false;
        }
        BedrockOreFloorBlockEntity originalEntity = access.blockEntity();
        MaterialId originalMaterial = originalEntity == null
            || originalEntity.state() == null
            ? null
            : originalEntity.state().material();
        boolean changesBlockKind = !original.is(floorState.getBlock());
        if (changesBlockKind && !access.setBlock(floorState)) {
            return false;
        }
        BedrockOreFloorBlockEntity floor = access.blockEntity();
        if (floor != null) {
            floor.initialize(definition);
            return true;
        }
        if (changesBlockKind && access.setBlock(original) && originalMaterial != null) {
            BedrockOreFloorBlockEntity restored = access.blockEntity();
            if (restored != null) {
                restored.initialize(originalMaterial);
            }
        }
        return false;
    }

    interface FloorWorldAccess {
        BlockState blockState();

        boolean setBlock(BlockState state);

        BedrockOreFloorBlockEntity blockEntity();
    }

    private static long chunkSeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId catalogId,
        int chunkX,
        int chunkZ
    ) {
        long seed = mix64(worldSeed ^ stableIdHash(dimensionId));
        seed = mix64(seed ^ Long.rotateLeft(stableIdHash(catalogId), 23));
        seed = mix64(seed ^ (long) chunkX * 0x632b_e59b_d9b4_e019L);
        return mix64(seed ^ (long) chunkZ * 0x9e37_79b9_7f4a_7c15L);
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }

    private static long stableIdHash(NamespacedId id) {
        long hash = HASH_OFFSET;
        String value = id.toString();
        for (int index = 0; index < value.length(); index++) {
            hash ^= value.charAt(index);
            hash *= HASH_PRIME;
        }
        return hash;
    }
}
