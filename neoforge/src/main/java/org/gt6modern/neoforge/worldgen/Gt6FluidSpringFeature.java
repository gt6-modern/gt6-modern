// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.FluidSpringGrassPlanner;
import org.gt6modern.core.worldgen.OverworldFluidSprings;

/**
 * T127G task 9 (D096): NeoForge placement adapter for the Overworld
 * {@code WorldgenFluidSpring} registrations (WorldgenFluidSpring.java
 * L61-L106, Loader_Worldgen.java L782-L788).
 *
 * <p>Legacy semantics carried over: the per-chunk {@code 1/mProbability}
 * roll in catalog registration order from a chunk-coordinate-derived seed
 * (the D092/D095(e) stable chunk-seed family, replacing the legacy shared
 * decoration random); the "requires existing bedrock" gate at the chunk
 * center of the floor layer (modern {@code minBuildHeight} anchoring, D091
 * precedent); the capped Y1-6 fluid body with deepslate sealing of
 * non-opaque walls (L72-L75, one spring per chunk).</p>
 *
 * <p>Intentional difference (D096(e)): the legacy one-per-chunk
 * {@code CAN_GENERATE_BEDROCK_ORE} latch (mutual exclusion with the
 * bedrock-ore deposit, "has to be after Bedrock Ores") cannot be expressed
 * between two independent features without a shared per-chunk flag, and a
 * block probe cannot discriminate the deposit from the (since task 8 dense)
 * stone-layer deepslate-zone ores. The modern port keeps only the ordering
 * half (the {@code add_overworld_fluid_springs} modifier sorts between the
 * bedrock-ore and small-ore modifiers, mirroring the legacy registration
 * order) and accepts the rare co-occurrence — P(spring) ≈ 3% times
 * P(deposit) ≈ 0.5% ≈ 0.015% per chunk; when both hit, the spring body
 * overwrites deposit cells in its footprint, mirroring the legacy
 * write-order the latch only gated.</p>
 *
 * <p>D106 additionally installs initialized, generated-only spring source
 * BlockEntities at successful floor rolls. T127G-W-E2 then consumes the
 * completed body RNG stream for legacy indicator grass. Finite-fluid behavior
 * and foreign-dimension springs remain outside this slice.</p>
 */
public final class Gt6FluidSpringFeature extends Feature<NoneFeatureConfiguration> {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;
    private static final NamespacedId FEATURE_ID =
        NamespacedId.parse("gt6modern:fluid_spring");

    public Gt6FluidSpringFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int floorY = level.getMinBuildHeight();
        BlockPos center = new BlockPos(
            chunk.getMinBlockX() + 8, floorY, chunk.getMinBlockZ() + 8
        );
        // Legacy gate (WorldgenFluidSpring.java L66-L67): the spring
        // requires an existing bedrock block at the chunk center of the
        // floor layer.
        if (!level.getBlockState(center).is(Blocks.BEDROCK)) {
            return false;
        }
        Random random = new Random(chunkSeed(
            level.getSeed(),
            WorldgenLocationAdapter.adapt(
                ((ServerLevel) level.getLevel()).dimension().location()
            ),
            FEATURE_ID,
            chunk.x,
            chunk.z
        ));
        for (FluidSpringDefinition spring : OverworldFluidSprings.springs()) {
            // Legacy L62/L64: the catalog order is the roll order; the
            // first passing registration places the one spring of this
            // chunk.
            if (random.nextInt(spring.probability()) != 0) {
                continue;
            }
            FluidSpringPlacementOrchestrator.place(random,
                bodyRandom -> placeBody(level, chunk, floorY, spring, bodyRandom),
                indicatorRandom -> placeIndicatorGrass(level, chunk, spring.indicatorType(), indicatorRandom));
            return true;
        }
        return false;
    }

    /**
     * The capped Y1-6 body with deepslate wall sealing
     * (WorldgenFluidSpring.java L72-L75): for every level {@code i} of
     * 0..6, the shrinking square {@code [min+i, max-i]} places the fluid
     * at {@code floorY+i} ({@code i > 0}; the floor row Y0 keeps the
     * bedrock) and seals a non-opaque block above the body at
     * {@code floorY+i+1} with deepslate-family stone (legacy EtFu
     * deepslate fallback stone; the modern direct translation is vanilla
     * deepslate).
     */
    static void placeBody(
        WorldGenLevel level,
        ChunkPos chunk,
        int floorY,
        FluidSpringDefinition spring,
        Random random
    ) {
        Block bodyBlock = org.gt6modern.neoforge.registration.Gt6Blocks
            .fluidBodyBlock(spring.bodyBlock());
        if (bodyBlock == null) {
            // The vanilla lava spring resolves through the vanilla block.
            if ("minecraft".equals(spring.bodyBlock().namespace())) {
                bodyBlock = Blocks.LAVA;
            } else {
                return;
            }
        }
        BlockState bodyState = bodyBlock.defaultBlockState();
        FluidSpringBodyScheduler.placeBody(new FluidSpringBodyScheduler.Access() {
            private BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            @Override public boolean isSolid(int x, int y, int z) {
                BlockPos pos = pos(x, y, z); return level.getBlockState(pos).isSolidRender(level, pos);
            }
            @Override public boolean canWrite(int x, int y, int z) { return level.ensureCanWrite(pos(x, y, z)); }
            @Override public boolean setSeal(int x, int y, int z) {
                return level.setBlock(pos(x, y, z), Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            @Override public boolean setBody(int x, int y, int z) {
                return level.setBlock(pos(x, y, z), bodyState, Block.UPDATE_CLIENTS);
            }
            @Override public boolean isBedrock(int x, int y, int z) { return level.getBlockState(pos(x, y, z)).is(Blocks.BEDROCK); }
            @Override public boolean placeSpring(int x, int y, int z, FluidSpringDefinition def) {
                BlockPos pos = pos(x, y, z); return level.ensureCanWrite(pos) && placeInitializedSpring(level, pos, def);
            }
        }, chunk.getMinBlockX(), chunk.getMaxBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockZ(), floorY, random, spring);
    }

    /** Atomic floor replacement: an unavailable BE restores the original bedrock. */
    static boolean placeInitializedSpring(WorldGenLevel level, BlockPos pos, FluidSpringDefinition spring) {
        return placeInitializedSpring(new SpringWorldAccess() {
            @Override public BlockState blockState() { return level.getBlockState(pos); }
            @Override public boolean setBlock(BlockState state) { return level.setBlock(pos, state, Block.UPDATE_CLIENTS); }
            @Override public FluidSpringBlockEntity blockEntity() {
                return level.getBlockEntity(pos) instanceof FluidSpringBlockEntity source ? source : null;
            }
        }, org.gt6modern.neoforge.registration.Gt6Blocks.FLUID_SPRING.get().defaultBlockState(), spring);
    }

    static boolean placeInitializedSpring(SpringWorldAccess access, BlockState springBlock,
                                          FluidSpringDefinition spring) {
        BlockState original = access.blockState();
        if (!original.is(Blocks.BEDROCK) || !access.setBlock(springBlock)) return false;
        FluidSpringBlockEntity source = access.blockEntity();
        if (source != null) {
            source.initialize(spring);
            return true;
        }
        access.setBlock(original);
        return false;
    }

    static void placeIndicatorGrass(WorldGenLevel level, ChunkPos chunk, int indicatorType, Random random) {
        FluidSpringGrassPlanner.place(new FluidSpringGrassPlanner.Access() {
            @Override public FluidSpringGrassPlanner.CellKind cell(int x, int y, int z) {
                BlockPos pos = new BlockPos(x, y, z); BlockState state = level.getBlockState(pos);
                if (!state.getFluidState().isEmpty()) return FluidSpringGrassPlanner.CellKind.LIQUID;
                if (state.is(Blocks.FARMLAND)) return FluidSpringGrassPlanner.CellKind.FARMLAND;
                if (!state.isSolidRender(level, pos)) return FluidSpringGrassPlanner.CellKind.NON_OPAQUE;
                if (state.is(BlockTags.LOGS)) return FluidSpringGrassPlanner.CellKind.WOOD;
                if (state.is(BlockTags.LEAVES)) return FluidSpringGrassPlanner.CellKind.LEAVES;
                return isPlantableIndicatorGrass(state) ? FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS
                    : FluidSpringGrassPlanner.CellKind.OTHER_OPAQUE;
            }
            @Override public void placeIndicator(int x, int y, int z, int type) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.ensureCanWrite(pos)) level.setBlock(pos,
                    indicatorState(type), Block.UPDATE_CLIENTS);
            }
        // WD.waterLevel() is the top water cell (62), while modern sea level
        // is the boundary immediately above it (63).
        }, chunk.getMinBlockX(), chunk.getMinBlockZ(), level.getMaxBuildHeight(),
            level.getSeaLevel() - 1, indicatorType, random);
    }

    /** Exact modern counterpart of legacy plantableGrass after BlockGrass self-registers. */
    static boolean isPlantableIndicatorGrass(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(
            org.gt6modern.neoforge.registration.Gt6Blocks.FLUID_SPRING_INDICATOR_GRASS.get()
        );
    }

    static BlockState indicatorState(int type) {
        return org.gt6modern.neoforge.registration.Gt6Blocks.FLUID_SPRING_INDICATOR_GRASS.get()
            .defaultBlockState().setValue(org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock.KIND,
                org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock.Kind.fromIndicatorType(type));
    }

    interface SpringWorldAccess {
        BlockState blockState();
        boolean setBlock(BlockState state);
        FluidSpringBlockEntity blockEntity();
    }

    private static long chunkSeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId featureId,
        int chunkX,
        int chunkZ
    ) {
        long seed = mix64(worldSeed ^ stableIdHash(dimensionId));
        seed = mix64(seed ^ Long.rotateLeft(stableIdHash(featureId), 23));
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
