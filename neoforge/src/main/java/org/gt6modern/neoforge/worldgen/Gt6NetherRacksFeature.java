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
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.gt6modern.core.worldgen.NetherRacks;

/**
 * T127G-W-I3b (D102): NeoForge adapter for the legacy {@code WorldgenRacks}
 * pass ("nether.rocks", Loader_Worldgen.java L619,
 * WorldgenRacks.java L40-L78).
 *
 * <p>Legacy semantics carried over: the per-chunk 50% dice
 * (L41 nextBoolean()); checkForMajorWorldgen resolves to the empty set (D097
 * precedent, recorded in D102 — no modern major-worldgen registry exists);
 * sixteen column attempts, each a random (x, z) in the chunk (L43-L44); the
 * scan starts at {@code rng(bedrock-at-ceiling ? 200 : 80) + 47} and walks
 * down at most 40 cells (L45), breaking on liquid/farmland, skipping air, and
 * requiring a grass/ground/sand/rock contact material (L47-L48) with an
 * easily replaceable cell above (L49, the modern air check); the rack payload
 * is the T120-verbatim 24-branch table of {@link NetherRacks.BranchTable}
 * (L52-L76), with the debris 1/4 sub-roll drawn from the same stream.</p>
 *
 * <p>The 1.21.1 Nether ceiling is y127 (legacy y255 bedrock probe re-anchored
 * per the recce Q2): {@code bedrock(x, 255, z)} becomes a bedrock probe at
 * the level's maximum build height minus one.</p>
 *
 * <p>R6 boundary (D098/D102): the rack and its payload are decorative
 * content — no ore registration; a debris payload drops nothing (the ancient
 * debris material is parity-by-absence) and does not violate D098.</p>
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
        // Legacy L41: the 50% chunk dice.
        if (random.nextBoolean()) {
            return false;
        }
        var rackSupplier = org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR;
        if (rackSupplier == null) {
            return false;
        }
        Block rack = rackSupplier.get();
        int maxBuild = level.getMaxBuildHeight();
        int minBuild = level.getMinBuildHeight();
        boolean placedAny = false;
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        // Legacy L43: sixteen column attempts.
        for (int attempt = 0; attempt < 16; attempt++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            // Legacy L45: ceiling-bedrock column ? 200 : 80 band, +47, down
            // at most 40 cells. The 1.21.1 ceiling probe is maxBuild-1
            // (legacy y255 bedrock, recce Q2 re-anchor).
            probe.set(x, maxBuild - 1, z);
            boolean ceilingBedrock = level.getBlockState(probe).is(Blocks.BEDROCK);
            int bandTop = random.nextInt(ceilingBedrock ? 200 : 80) + 47;
            int floor = Math.max(minBuild, bandTop - 40);
            for (int y = Math.min(maxBuild - 1, bandTop); y > floor; y--) {
                probe.set(x, y, z);
                BlockState contact = level.getBlockState(probe);
                // Legacy L46: stop the column at liquid or farmland.
                if (!contact.getFluidState().isEmpty() || contact.is(Blocks.FARMLAND)) {
                    break;
                }
                // Legacy L47: skip air.
                if (contact.isAir()) {
                    continue;
                }
                // Legacy L48: grass/ground/sand/rock contact materials only.
                // 1.21.1 removed Material; the natural-full-cube predicate
                // (full collision shape, non-liquid) is the faithful
                // translation of that material class set in the Nether
                // (D102 intentional-difference note).
                if (!contact.isCollisionShapeFullBlock(level, probe)) {
                    continue;
                }
                target.set(x, y + 1, z);
                if (!level.getBlockState(target).isAir() || !level.ensureCanWrite(target)) {
                    // Legacy WD.easyRep: the cell above must be replaceable.
                    break;
                }
                NetherRackPayload payload = NetherRacks.BranchTable.payloadFor(
                    random.nextInt(NetherRacks.BranchTable.BRANCH_COUNT),
                    classifyContact(contact),
                    random::nextInt
                );
                BlockState state = rackState(rack, payload);
                if (state != null
                    && state.canSurvive(level, target)
                    && level.setBlock(target, state, Block.UPDATE_CLIENTS)) {
                    placedAny = true;
                }
                break;
            }
        }
        return placedAny;
    }

    private static BlockState rackState(Block rack, NetherRackPayload payload) {
        org.gt6modern.neoforge.block.NetherRackBlock rackBlock =
            (org.gt6modern.neoforge.block.NetherRackBlock) rack;
        return rackBlock.stateForVariant(
            org.gt6modern.neoforge.block.NetherRackVariant.fromPayload(payload)
        );
    }

    /** The contact classes the legacy 24-branch table keys on. */
    static NetherRacks.Contact classifyContact(BlockState contact) {
        if (contact.is(Blocks.NETHER_BRICKS)) {
            return NetherRacks.Contact.NETHER_BRICK;
        }
        if (contact.is(Blocks.SOUL_SAND) || contact.is(Blocks.SOUL_SOIL)) {
            // Legacy also matched the NeLi/NePl soul soil items; vanilla
            // soul_soil is the 1.21.1 equivalent.
            return NetherRacks.Contact.SOUL_SAND;
        }
        if (contact.is(Blocks.GRAVEL)) {
            return NetherRacks.Contact.GRAVEL;
        }
        return NetherRacks.Contact.OTHER_ROCK;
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
