// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;

/**
 * T127G-W-I3a (D101): the single Nether lava spring (legacy
 * {@code WorldgenFluidSpring} "nether.fluid.lava", Loader_Worldgen.java
 * L797, GEN_NETHER).
 *
 * <p>Legacy semantics carried over (WorldgenFluidSpring.java L61-L106 with
 * the {@code DIM_NETHER} branches): the per-chunk 1/100 roll in catalog
 * order from a chunk-coordinate-derived seed (the D092/D095(e)/D100 stable
 * chunk-seed family, dimension-id mixed like every W-I feature); the
 * bedrock gate at the chunk center of the floor layer; the capped Y1-6
 * lava body with the muffin walls sealed by <b>netherrack</b> (legacy L69:
 * {@code aDimType == DIM_NETHER ? Blocks.netherrack : deepslate} — no
 * deepslate exists in the Nether and none may leak, D100).</p>
 *
 * <p>Same deferrals as the Overworld spring (D096/D100): the infinite
 * spring TileEntity (machine domain) and the indicator type (1,
 * yellow/brown grass — no plantable surface in the Nether) are not
 * placed. Body-only: vanilla lava (the legacy body block is
 * {@code Blocks.lava} with meta 0).</p>
 */
public final class Gt6NetherLavaSpringFeature extends Feature<NoneFeatureConfiguration> {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;
    private static final NamespacedId FEATURE_ID =
        NamespacedId.parse("gt6modern:nether_lava_spring");

    public Gt6NetherLavaSpringFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.NETHER) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int floorY = level.getMinBuildHeight();
        BlockPos center = new BlockPos(
            chunk.getMinBlockX() + 8, floorY, chunk.getMinBlockZ() + 8
        );
        // Legacy L66-L67: the spring requires bedrock at the chunk center
        // of the floor layer (Nether bedrock floor y0).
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
        for (FluidSpringDefinition spring : NetherLavaSprings.springs()) {
            if (random.nextInt(spring.probability()) != 0) {
                continue;
            }
            placeBody(level, chunk, floorY, spring);
            return true;
        }
        return false;
    }

    /**
     * The capped Y1-6 lava body with netherrack wall sealing (legacy
     * L69-L80, the DIM_NETHER branch): every level {@code i} of 0..6, the
     * shrinking square seals non-opaque blocks above the body with
     * netherrack and fills the body cell (i > 0) with vanilla lava.
     */
    private static void placeBody(
        WorldGenLevel level,
        ChunkPos chunk,
        int floorY,
        FluidSpringDefinition spring
    ) {
        Block bodyBlock;
        if ("minecraft".equals(spring.bodyBlock().namespace())) {
            bodyBlock = "lava".equals(spring.bodyBlock().path())
                ? Blocks.LAVA
                : null;
        } else {
            bodyBlock = org.gt6modern.neoforge.registration.Gt6Blocks
                .fluidBodyBlock(spring.bodyBlock());
        }
        if (bodyBlock == null) {
            return;
        }
        BlockState bodyState = bodyBlock.defaultBlockState();
        BlockState sealState = Blocks.NETHERRACK.defaultBlockState();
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
                        // Legacy L69: netherrack in the Nether (never
                        // deepslate, D100).
                        level.setBlock(target, sealState, Block.UPDATE_CLIENTS);
                    }
                    if (i > 0) {
                        target.set(x, floorY + i, z);
                        if (level.ensureCanWrite(target)) {
                            level.setBlock(target, bodyState, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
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
