// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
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
        if (!supportsDimension(level.getLevel().dimension())) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        int floorY = level.getMinBuildHeight();
        LavaPlacementAccess access = new WorldGenSpringAccess() {
            @Override
            public BlockState blockState(int x, int y, int z) {
                return level.getBlockState(new BlockPos(x, y, z));
            }

            @Override
            public boolean isSolid(int x, int y, int z) {
                BlockPos position = new BlockPos(x, y, z);
                return level.getBlockState(position).isSolidRender(level, position);
            }

            @Override
            public boolean canWrite(int x, int y, int z) {
                return level.ensureCanWrite(new BlockPos(x, y, z));
            }

            @Override
            public boolean setSeal(
                int x,
                int y,
                int z,
                BlockState sealState
            ) {
                return level.setBlock(
                    new BlockPos(x, y, z),
                    sealState,
                    Block.UPDATE_CLIENTS
                );
            }

            @Override
            public boolean setBody(int x, int y, int z, BlockState bodyState) {
                return level.setBlock(
                    new BlockPos(x, y, z), bodyState, Block.UPDATE_CLIENTS
                );
            }
            @Override public void placeSpring(int x, int y, int z, FluidSpringDefinition spring) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.ensureCanWrite(pos) && level.setBlock(pos,
                        org.gt6modern.neoforge.registration.Gt6Blocks.FLUID_SPRING.get()
                            .defaultBlockState(), Block.UPDATE_CLIENTS)
                    && level.getBlockEntity(pos) instanceof FluidSpringBlockEntity source) {
                    source.initialize(spring);
                }
            }
        };
        // Legacy L66-L67: the spring requires bedrock at the chunk center
        // of the floor layer (Nether bedrock floor y0).
        if (!hasBedrockFloor(
                access, chunk.getMinBlockX(), chunk.getMinBlockZ(), floorY)) {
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
            if (!passesProbability(random, spring.probability())) {
                continue;
            }
            Block bodyBlock = resolveBodyBlock(spring);
            return bodyBlock != null && placeBody(
                access,
                chunk.getMinBlockX(),
                chunk.getMaxBlockX(),
                chunk.getMinBlockZ(),
                chunk.getMaxBlockZ(),
                floorY,
                bodyBlock.defaultBlockState(), random, spring
            );
        }
        return false;
    }

    /**
     * The capped Y1-6 lava body with netherrack wall sealing (legacy
     * L69-L80, the DIM_NETHER branch): every level {@code i} of 0..6, the
     * shrinking square seals non-opaque blocks above the body with
     * netherrack and fills the body cell (i > 0) with vanilla lava.
     */
    static boolean placeBody(
        LavaPlacementAccess access,
        int minX,
        int maxX,
        int minZ,
        int maxZ,
        int floorY,
        BlockState bodyState,
        Random random,
        FluidSpringDefinition spring
    ) {
        boolean bodyPlaced = false;
        for (int i = 0; i <= 6; i++) {
            for (int x = minX + i; x <= maxX - i; x++) {
                for (int z = minZ + i; z <= maxZ - i; z++) {
                    int sealY = floorY + i + 1;
                    if (!access.isSolid(x, sealY, z)
                        && access.canWrite(x, sealY, z)) {
                        // Legacy L69: netherrack in the Nether (never
                        // deepslate, D100).
                        access.setSeal(x, sealY, z, netherrackSealState());
                    }
                    if (i > 0) {
                        int bodyY = floorY + i;
                        if (access.canWrite(x, bodyY, z)) {
                            bodyPlaced |= access.setBody(x, bodyY, z, bodyState);
                        }
                    }
                    if (spring.hasSpringFluid() && i > 2 && random.nextInt(16) == 0
                        && isExactBedrock(access.blockState(x, floorY, z))
                        && access instanceof WorldGenSpringAccess worldAccess) {
                        worldAccess.placeSpring(x, floorY, z, spring);
                    }
                }
            }
        }
        return bodyPlaced;
    }

    // Legacy body-only test seam retained for the previous D101 coverage.
    static boolean placeBody(LavaPlacementAccess access, int minX, int maxX, int minZ, int maxZ,
                             int floorY, BlockState bodyState) {
        return placeBody(access, minX, maxX, minZ, maxZ, floorY, bodyState,
            new Random(0L), NetherLavaSprings.LAVA);
    }

    static boolean supportsDimension(ResourceKey<Level> dimension) {
        return Level.NETHER.equals(dimension);
    }

    static boolean hasBedrockFloor(
        LavaPlacementAccess access,
        int minX,
        int minZ,
        int floorY
    ) {
        return isExactBedrock(access.blockState(minX + 8, floorY, minZ + 8));
    }

    /** Production-used exact floor-host predicate for the dedicated spring. */
    static boolean isExactBedrock(BlockState state) {
        return state.is(Blocks.BEDROCK);
    }

    /** Production-used seal state for the legacy Nether-only branch. */
    static BlockState netherrackSealState() {
        return Blocks.NETHERRACK.defaultBlockState();
    }

    static boolean passesProbability(Random random, int probability) {
        return random.nextInt(probability) == 0;
    }

    static Block resolveBodyBlock(FluidSpringDefinition spring) {
        if ("minecraft".equals(spring.bodyBlock().namespace())) {
            return "lava".equals(spring.bodyBlock().path()) ? Blocks.LAVA : null;
        }
        return org.gt6modern.neoforge.registration.Gt6Blocks
            .fluidBodyBlock(spring.bodyBlock());
    }

    interface LavaPlacementAccess {
        BlockState blockState(int x, int y, int z);

        boolean isSolid(int x, int y, int z);

        boolean canWrite(int x, int y, int z);

        boolean setSeal(int x, int y, int z, BlockState sealState);

        boolean setBody(int x, int y, int z, BlockState bodyState);
    }

    private interface WorldGenSpringAccess extends LavaPlacementAccess {
        void placeSpring(int x, int y, int z, FluidSpringDefinition spring);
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
