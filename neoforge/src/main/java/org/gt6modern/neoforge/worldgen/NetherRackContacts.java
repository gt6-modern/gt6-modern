// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.NetherRacks;

/**
 * Reviewed 1.21.1 translation of the four legacy contact-material classes used
 * by {@code WorldgenRacks.java L60-L64}. The legacy grass/ground/sand/rock
 * buckets are represented by exact base-Nether terrain identities; unrelated
 * full cubes and organic decoration are deliberately not eligible.
 */
public final class NetherRackContacts {
    private static final Set<Block> OTHER_NATURAL_ROCKS = Set.of(
        Blocks.NETHERRACK,
        Blocks.BEDROCK,
        Blocks.BASALT,
        Blocks.POLISHED_BASALT,
        Blocks.BLACKSTONE,
        Blocks.GILDED_BLACKSTONE,
        Blocks.MAGMA_BLOCK,
        Blocks.NETHER_GOLD_ORE,
        Blocks.NETHER_QUARTZ_ORE,
        Blocks.ANCIENT_DEBRIS,
        Blocks.CRIMSON_NYLIUM,
        Blocks.WARPED_NYLIUM
    );

    private NetherRackContacts() {
    }

    /** Returns both eligibility and the exact branch-table contact class. */
    public static Optional<NetherRacks.Contact> classify(BlockState state) {
        if (state.is(Blocks.NETHER_BRICKS)) {
            return Optional.of(NetherRacks.Contact.NETHER_BRICK);
        }
        if (state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)) {
            return Optional.of(NetherRacks.Contact.SOUL_SAND);
        }
        if (state.is(Blocks.GRAVEL)) {
            return Optional.of(NetherRacks.Contact.GRAVEL);
        }
        if (OTHER_NATURAL_ROCKS.contains(state.getBlock())) {
            return Optional.of(NetherRacks.Contact.OTHER_ROCK);
        }
        return Optional.empty();
    }
}
