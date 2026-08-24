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
 * roll from a chunk-coordinate-derived seed (the D092/D095(e) stable
 * chunk-seed family, replacing the legacy shared decoration random); the
 * "requires existing bedrock" gate at the chunk center of the floor layer
 * (modern {@code minBuildHeight} anchoring, D091 precedent); the mutual
 * exclusion with the bedrock-ore deposit (legacy's
 * {@code CAN_GENERATE_BEDROCK_ORE} latch, "has to be after Bedrock Ores" -
 * expressed here by generation order plus a deposit probe, because two
 * independent features cannot share a latch); the capped Y0-6 fluid body
 * with deepslate sealing of non-opaque walls (L72-L75, one spring per
 * chunk); and the catalog registration order as the roll order.</p>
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
            // Legacy L62/L64: first band-passing winner consumes the
            // one-spring-per-chunk latch.
            if (random.nextInt(spring.probability()) != 0) {
                continue;
            }
            if (bedrockOreDepositPresent(level, chunk, floorY)) {
                // The legacy latch: a bedrock-ore deposit in this chunk
                // consumes the spring slot (deposit probe, see class doc).
                return false;
            }
            placeBody(level, chunk, floorY, spring);
            return true;
        }
        return false;
    }

    /**
     * The capped Y1-6 body with deepslate wall sealing
     * (WorldgenFluidSpring.java L72-L75): for every level {@code i} of
     * 0..6, the shrinking square {@code [min+i, max-i]} places the fluid
     * at {@code floorY+i} ({@code i > 0}; floor row Y0 keeps the bedrock)
     * and seals a non-opaque block above the body at {@code floorY+i+1}
     * with deepslate-family stone (legacy EtFu deepslate fallback stone;
     * the modern direct translation is vanilla deepslate).
     */
    private static void placeBody(
        WorldGenLevel level,
        ChunkPos chunk,
        int floorY,
        FluidSpringDefinition spring
    ) {
        Block bodyBlock = org.gt6modern.neoforge.registration.Gt6Blocks
            .fluidBodyBlock(spring.bodyBlock());
        if (bodyBlock == null) {
            return;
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
                }
            }
        }
    }

    /**
     * Deposit probe for the legacy one-slot latch: the bedrock-ore muffin
     * is the only feature running before this one that can leave a GT6 ore
     * block inside its [5,11)² footprint above the floor (stone layers
     * replace stone-family hosts only, and the later features have not run
     * yet at this point of the underground-ores step).
     */
    private static boolean bedrockOreDepositPresent(
        WorldGenLevel level,
        ChunkPos chunk,
        int floorY
    ) {
        if (ORE_BLOCKS == null) {
            synchronized (Gt6FluidSpringFeature.class) {
                if (ORE_BLOCKS == null) {
                    java.util.Set<Block> blocks = new java.util.HashSet<>();
                    org.gt6modern.neoforge.registration.Gt6Blocks.oreBlocks()
                        .values()
                        .forEach(supplier -> blocks.add(supplier.get()));
                    ORE_BLOCKS = java.util.Set.copyOf(blocks);
                }
            }
        }
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int x = 5; x < 11; x++) {
            for (int z = 5; z < 11; z++) {
                for (int y = floorY + 1; y <= floorY + 7; y++) {
                    target.set(chunk.getMinBlockX() + x, y, chunk.getMinBlockZ() + z);
                    if (ORE_BLOCKS.contains(level.getBlockState(target).getBlock())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static volatile java.util.Set<Block> ORE_BLOCKS;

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
