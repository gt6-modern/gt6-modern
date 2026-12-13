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
import org.gt6modern.core.worldgen.WorldgenHashing;
import org.gt6modern.core.worldgen.BedrockOreCatalog;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.BedrockOrePlacementPlanner;
import org.gt6modern.core.worldgen.NetherWorldgenSemantics;
import org.gt6modern.core.worldgen.WorldgenLocation;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;

/**
 * NeoForge placement adapter for the pure GT6 bedrock-ore model (D091).
 *
 * <p>Legacy semantics carried over: per-chunk independent 1-in-N rolls in
 * catalog order, the "requires existing bedrock" gate at the chunk center of
 * the floor layer, and the muffin-blob block positions planned roll-for-roll
 * by the core planner. The two unminable floor-block kinds preserve their
 * winning material in a generated-only BlockEntity; extraction machines remain
 * outside this adapter. The indicator rocks place the deposit's vein material
 * through the shared material-payload marker (the modern successor of the
 * legacy {@code 32757} rock), and the bedrock-indicator flower batch resolves
 * each legacy FlowersA/B metadata pair to a stable generated-only plant and
 * continues the winner's placement RNG into the three legacy surface rings.
 * Since D092 the small-ore positions (muffin scatter + upward trails) place
 * through the host-aware small-ore family; the
 * extractable muffin ORE positions resolve through the dimension-specific
 * host at the target (deepslate in the Overworld, Netherrack in the Nether).</p>
 */
public final class Gt6BedrockOreFeature extends Feature<Gt6BedrockOreFeatureConfiguration> {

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

        // The dimension's own height accessor is NOT authoritative for a chunk that is
        // still being generated: a WorldGenLevel can report minBuildHeight -64 while the
        // backing ChunkAccess only stores y >= 0 (issue #372). Validate against the chunk
        // we are about to write into, and do it before the floor-center probe so an
        // out-of-range anchor can neither be read nor written.
        // The writing object is the chunk's BlockEntity/state storage, so its generation
        // height accessor is the only authority here; WorldGenRegion delegates to the
        // ServerLevel and would accept the very Y the backing chunk rejects.
        net.minecraft.world.level.chunk.ChunkAccess targetChunk =
            level.getChunk(chunk.x, chunk.z);
        net.minecraft.world.level.LevelHeightAccessor height =
            targetChunk.getHeightAccessorForGeneration();
        int floorY = floorAnchorY(height.getMinBuildHeight());
        if (!isWithinChunkHeight(height, floorY)) {
            return false;
        }
        // Legacy gate (WorldgenOresBedrock.java L183-185): the deposit requires
        // an existing bedrock block at the chunk center of the floor layer.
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
                // ensureCanWrite only answers "is this region writable", not "does this Y
                // exist in this dimension": a y outside [minBuildHeight, maxBuildHeight)
                // passes it and the write is then dropped silently. Check the bounds too,
                // so a misplaced floor anchor can never produce an orphan block entity.
                if (!isWithinChunkHeight(height, target.getY())
                        || !level.ensureCanWrite(target)) {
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
            if (placeIndicatorMarkers(winner, (flower, rockPayload) ->
                BedrockIndicatorFlowerPlacement.place(
                    level, chunk, serverLevel.dimension(), flower,
                    rockPayload, random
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

    static boolean placeIndicatorMarkers(
        BedrockOreDefinition winner,
        IndicatorMarkerPlacer placer
    ) {
        return placer.place(
            winner.indicatorFlower(), rockPayload(winner)
        ) > 0;
    }

    /**
     * Legacy {@code tRocks}: the rock half only exists when indicator rocks are
     * enabled and the deposit's vein material has a modern carrier form, so an
     * unsupported payload reproduces legacy {@code tRocks == false} exactly
     * (no arbitration roll, flowers only).
     */
    static Optional<MaterialId> rockPayload(BedrockOreDefinition winner) {
        return winner.indicatorRocks()
            && StoneLayerIndicatorRockDrops.supports(winner.primaryMaterial())
            ? Optional.of(winner.primaryMaterial())
            : Optional.empty();
    }

    @FunctionalInterface
    interface IndicatorMarkerPlacer {
        int place(
            BedrockOreDefinition.IndicatorFlower flower,
            Optional<MaterialId> rockPayload
        );
    }


    /**
     * Whether {@code y} is actually storable by the chunk being generated. Never assume
     * the WorldGenLevel bounds match it; see the note at the floor-anchor check.
     */
    private static boolean isWithinChunkHeight(
        net.minecraft.world.level.LevelHeightAccessor height, int y
    ) {
        return y >= height.getMinBuildHeight() && y < height.getMaxBuildHeight();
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

            @Override
            public void removeBlockEntity() {
                // WorldGenLevel has no removal API; the BlockEntity map lives on the chunk.
                level.getChunk(pos.getX() >> 4, pos.getZ() >> 4).removeBlockEntity(pos);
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
        // setBlock returning true does NOT prove the block was written: outside the
        // world's vertical bounds the level silently drops the write and still returns
        // true, while newBlockEntity has already produced a block entity. That pair
        // (no block, orphan BE) is what LevelChunk reports as a block state mismatch on
        // every load.
        if (!access.blockState().is(floorState.getBlock())) {
            // The write was dropped, yet setBlock has already created or replaced the
            // block entity. Returning alone would leave that orphan behind, and for a
            // sibling floor it would also skip the rollback below, stranding an
            // uninitialized BE of the wrong kind over an unchanged host. Restore the
            // host explicitly on every path.
            restoreHost(access, original, originalMaterial, changesBlockKind);
            return false;
        }
        BedrockOreFloorBlockEntity floor = access.blockEntity();
        if (floor != null) {
            // WorldGenRegion / ProtoChunk may still hold a cached BlockEntity
            // from the previous block kind, whose recorded state no longer
            // matches the actual block placed at this position. Re-synchronize
            // it before initialize so the winner payload is not written
            // against a stale block state.
            if (floor.getBlockState() != access.blockState()) {
                floor.setBlockState(access.blockState());
            }
            floor.initialize(definition);
            return true;
        }
        restoreHost(access, original, originalMaterial, changesBlockKind);
        return false;
    }

    /**
     * Undo a failed floor placement: put the previous host block back and, when the
     * host carried a floor payload, reinitialize a block entity with the original
     * material. Called on every rejection path so a half-applied write never leaves an
     * uninitialized or wrong-kind block entity behind.
     */
    private static void restoreHost(
        FloorWorldAccess access,
        BlockState original,
        MaterialId originalMaterial,
        boolean changesBlockKind
    ) {
        if (!changesBlockKind) {
            return;
        }
        // Destroy the ghost before restoring: setBlock already produced a block entity,
        // and for a plain bedrock host there is nothing to re-initialize it with, so
        // leaving it in place is exactly the orphan issue #372 reports.
        access.removeBlockEntity();
        if (!access.setBlock(original)) {
            return;
        }
        if (originalMaterial == null) {
            return;
        }
        BedrockOreFloorBlockEntity restored = access.blockEntity();
        if (restored != null) {
            if (restored.getBlockState() != access.blockState()) {
                restored.setBlockState(access.blockState());
            }
            restored.initialize(originalMaterial);
        }
    }

    interface FloorWorldAccess {
        BlockState blockState();

        boolean setBlock(BlockState state);

        BedrockOreFloorBlockEntity blockEntity();

        /** Drops the block entity at this position; the block-level API has no equivalent. */
        void removeBlockEntity();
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
