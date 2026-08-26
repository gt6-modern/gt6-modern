// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.gt6modern.core.worldgen.NetherRacks;

/**
 * T127G-W-I3b (D102): NeoForge adapter for the legacy {@code WorldgenRacks}
 * pass ("nether.rocks", Loader_Worldgen.java L619,
 * WorldgenRacks.java L52-L96).
 *
 * <p>Legacy semantics carried over: the per-chunk 50% dice
 * (L54 nextBoolean()); checkForMajorWorldgen resolves to the empty set (D097
 * precedent, recorded in D102 — no modern major-worldgen registry exists);
 * sixteen column attempts, each a random (x, z) in the chunk (L57-L58); the
 * scan starts at {@code rng(bedrock-at-ceiling ? 200 : 80) + 47} and walks
 * down at most 40 cells (L59), breaking on liquid/farmland, skipping air, and
 * requiring a reviewed grass/ground/sand/rock contact (L60-L63) with an
 * easily replaceable cell above (L64, the modern air check); the rack payload
 * is the T120-verbatim 24-branch table of {@link NetherRacks.BranchTable}
 * (L65-L90), with the debris 1/4 sub-roll drawn from the same stream.</p>
 *
 * <p>The 1.21.1 Nether ceiling is y127 (legacy y255 bedrock probe re-anchored
 * per the recce Q2): the probe is {@code minBuildHeight + logicalHeight - 1},
 * deliberately independent of the dimension's larger physical build height.</p>
 *
 * <p>R6 boundary (D098/D102): the rack and its payload are decorative
 * content — no ore registration. Debris payloads are reviewed loose material
 * forms and do not violate D098's small/bedrock-worldgen parity-by-absence.</p>
 */
public final class Gt6NetherRacksFeature extends Feature<NoneFeatureConfiguration> {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;
    private static final NamespacedId FEATURE_ID =
        NamespacedId.parse("gt6modern:nether_rocks");

    public Gt6NetherRacksFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.NETHER) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        Random random = new Random(chunkSeed(
            level.getSeed(),
            WorldgenLocationAdapter.adapt(
                ((ServerLevel) level.getLevel()).dimension().location()
            ),
            FEATURE_ID,
            chunk.x,
            chunk.z
        ));
        var rackSupplier = org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR;
        if (rackSupplier == null) {
            return false;
        }
        Block rack = rackSupplier.get();
        RackPlacementAccess access = new RackPlacementAccess() {
            @Override
            public BlockState blockState(int x, int y, int z) {
                return level.getBlockState(new BlockPos(x, y, z));
            }

            @Override
            public boolean canWrite(int x, int y, int z) {
                return level.ensureCanWrite(new BlockPos(x, y, z));
            }

            @Override
            public boolean hasLiquidNeighbor(int x, int y, int z) {
                BlockPos position = new BlockPos(x, y, z);
                for (Direction direction : LIQUID_NEIGHBOR_DIRECTIONS) {
                    if (!level.getFluidState(position.relative(direction)).isEmpty()) {
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean setBlock(int x, int y, int z, BlockState state) {
                return level.setBlock(
                    new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS
                );
            }
        };
        return placeRacksInChunk(
            access,
            chunk.getMinBlockX(),
            chunk.getMinBlockZ(),
            level.getMinBuildHeight(),
            level.getMaxBuildHeight(),
            level.getLevel().dimensionType().logicalHeight(),
            rack,
            random
        );
    }

    /**
     * Production-used deterministic scheduler seam. The runtime {@link #place}
     * method delegates its complete legacy gate, draw schedule, logical-ceiling
     * probe, scan, and placement pass here so focused tests observe the same
     * execution path rather than parallel arithmetic helpers.
     */
    static boolean placeRacksInChunk(
        RackPlacementAccess access,
        int chunkMinX,
        int chunkMinZ,
        int minBuildHeight,
        int maxBuildHeight,
        int logicalHeight,
        Block rack,
        Random random
    ) {
        // Legacy L54: the 50% chunk dice short-circuits every later draw/read.
        if (random.nextBoolean()) {
            return false;
        }
        int ceilingY = logicalCeilingY(minBuildHeight, logicalHeight);
        boolean placedAny = false;
        // Legacy L57: sixteen column attempts.
        for (int attempt = 0; attempt < 16; attempt++) {
            int x = chunkMinX + random.nextInt(16);
            int z = chunkMinZ + random.nextInt(16);
            // Legacy L59: ceiling-bedrock column ? 200 : 80 band, +47, down
            // at most 40 cells. The probe uses the logical, not physical,
            // dimension ceiling (vanilla Nether y127 rather than y255).
            boolean ceilingBedrock = access.blockState(x, ceilingY, z)
                .is(Blocks.BEDROCK);
            int bandTop = bandTop(random, ceilingBedrock);
            int startY = scanStartY(maxBuildHeight, bandTop);
            int floor = scanFloorExclusive(minBuildHeight, startY);
            for (int y = startY; y > floor; y--) {
                BlockState contact = access.blockState(x, y, z);
                // Legacy L61: stop the column at liquid or farmland.
                if (!contact.getFluidState().isEmpty() || contact.is(Blocks.FARMLAND)) {
                    break;
                }
                // Legacy L62: skip air.
                if (contact.isAir()) {
                    continue;
                }
                // Legacy L63: explicit modern translation of the four
                // grass/ground/sand/rock material classes.
                if (NetherRackContacts.classify(contact).isEmpty()) {
                    continue;
                }
                if (placeRackOnContact(access, x, y, z, rack, random)) {
                    placedAny = true;
                }
                break;
            }
        }
        return placedAny;
    }

    private static final Direction[] LIQUID_NEIGHBOR_DIRECTIONS = {
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    static int logicalCeilingY(int minBuildHeight, int logicalHeight) {
        if (logicalHeight <= 0) {
            throw new IllegalArgumentException("Logical height must be positive");
        }
        return Math.addExact(minBuildHeight, logicalHeight - 1);
    }

    static int bandTop(Random random, boolean ceilingBedrock) {
        return 47 + random.nextInt(ceilingBedrock ? 200 : 80);
    }

    static int scanStartY(int maxBuildHeight, int bandTop) {
        return Math.min(maxBuildHeight - 1, bandTop);
    }

    static int scanFloorExclusive(int minBuildHeight, int startY) {
        return Math.max(minBuildHeight, startY - 40);
    }

    /**
     * Production-used platform seam: checks the real support classifier,
     * target air/writeability, liquid survival, branch draw and state write.
     */
    static boolean placeRackOnContact(
        RackPlacementAccess access,
        int x,
        int contactY,
        int z,
        Block rack,
        Random random
    ) {
        BlockState support = access.blockState(x, contactY, z);
        if (NetherRackContacts.classify(support).isEmpty()) {
            return false;
        }
        int targetY = contactY + 1;
        if (!access.blockState(x, targetY, z).isAir()
            || !access.canWrite(x, targetY, z)
            || !org.gt6modern.neoforge.block.NetherRackBlock.canSurviveOn(
                support, access.hasLiquidNeighbor(x, targetY, z))) {
            return false;
        }
        NetherRackPayload payload = NetherRacks.BranchTable.payloadFor(
            random.nextInt(NetherRacks.BranchTable.BRANCH_COUNT),
            NetherRackContacts.classify(support).orElseThrow(),
            random::nextInt
        );
        return access.setBlock(x, targetY, z, rackState(rack, payload));
    }

    private static BlockState rackState(Block rack, NetherRackPayload payload) {
        org.gt6modern.neoforge.block.NetherRackBlock rackBlock =
            (org.gt6modern.neoforge.block.NetherRackBlock) rack;
        return rackBlock.stateForVariant(
            org.gt6modern.neoforge.block.NetherRackVariant.fromPayload(payload)
        );
    }

    /** Compatibility seam retained for focused classifier callers. */
    static NetherRacks.Contact classifyContact(BlockState contact) {
        return NetherRackContacts.classify(contact).orElseThrow(() ->
            new IllegalArgumentException("Ineligible Nether rack contact")
        );
    }

    interface RackPlacementAccess {
        BlockState blockState(int x, int y, int z);

        boolean canWrite(int x, int y, int z);

        boolean hasLiquidNeighbor(int x, int y, int z);

        boolean setBlock(int x, int y, int z, BlockState state);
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
