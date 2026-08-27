// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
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
 * <p>Deferrals (D096): the infinite spring TileEntity itself (machine
 * domain, D091 floor-block precedent - the legacy clean-install
 * {@code mSpringFluid == NF} shape is exactly a body without a TE), and
 * the yellow/brown indicator grass (no modern GT grass surface, D091
 * indicator-flower precedent).</p>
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
            placeBody(level, chunk, floorY, spring, random);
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
    private static void placeBody(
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
        int minX = chunk.getMinBlockX();
        int minZ = chunk.getMinBlockZ();
        int maxX = chunk.getMaxBlockX();
        int maxZ = chunk.getMaxBlockZ();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int i = 0; i <= 6; i++) {
            for (int x = minX + i; x <= maxX - i; x++) {
                for (int z = minZ + i; z <= maxZ - i; z++) {
                    target.set(x, floorY + i + 1, z);
                    BlockState above = level.getBlockState(target);
                    if (!above.isSolidRender(level, target) && level.ensureCanWrite(target)) {
                        level.setBlock(
                            target, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS
                        );
                    }
                    if (i > 0) {
                        target.set(x, floorY + i, z);
                        // Legacy L75 overwrites whatever occupies the body
                        // cell (stone included) with the fluid block.
                        if (level.ensureCanWrite(target)) {
                            level.setBlock(target, bodyState, Block.UPDATE_CLIENTS);
                        }
                    }
                    // Exact legacy L77-L79 order: every i>2 cell consumes the
                    // roll before testing whether its floor is still bedrock.
                    if (spring.hasSpringFluid() && i > 2 && random.nextInt(16) == 0) {
                        target.set(x, floorY, z);
                        if (level.getBlockState(target).is(Blocks.BEDROCK)
                            && level.ensureCanWrite(target)) {
                            placeInitializedSpring(level, target, spring);
                        }
                    }
                }
            }
        }
    }

    /** Atomic floor replacement: an unavailable BE restores the original bedrock. */
    static boolean placeInitializedSpring(WorldGenLevel level, BlockPos pos, FluidSpringDefinition spring) {
        BlockState original = level.getBlockState(pos);
        if (!original.is(Blocks.BEDROCK) || !level.setBlock(pos,
                org.gt6modern.neoforge.registration.Gt6Blocks.FLUID_SPRING.get().defaultBlockState(),
                Block.UPDATE_CLIENTS)) return false;
        if (level.getBlockEntity(pos) instanceof FluidSpringBlockEntity source) {
            source.initialize(spring);
            return true;
        }
        level.setBlock(pos, original, Block.UPDATE_CLIENTS);
        return false;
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
