// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;

/**
 * Platform port of {@code MultiItemBumbles.bumbleCanProduce} (pinned legacy
 * {@code 3703e403}): the machine requires one breathable neighbour block, then the
 * queen's product family needs its host block within the scan distance.
 *
 * <p>Only vanilla-checkable host blocks are implemented. The magical-biome family
 * (Thaumcraft) and the sticky family (rubber resin holes) have no vanilla host and
 * return false until their content lands (DROP_PENDING, G08 gap plan).</p>
 */
public final class BumbliaryProduceScan {

    private BumbliaryProduceScan() {
    }

    /** Legacy {@code bumbleCanProduce}: {@code family = meta / 100}, scan radius param. */
    public static boolean canProduce(Level level, BlockPos pos, int family, int distance) {
        if (!hasBreathableNeighbour(level, pos)) return false;
        return switch (family) {
            case 1 -> scan(level, pos, distance, BumbliaryProduceScan::water);
            case 2 -> false; // magical biome / Thaumcraft hosts: not ported
            case 3, 200 -> scan(level, pos, distance, BumbliaryProduceScan::netherWart);
            case 4, 202 -> level.dimension() == Level.END
                || scan(level, pos, distance, BumbliaryProduceScan::endHost);
            case 5, 203 -> scan(level, pos, distance, BumbliaryProduceScan::stone);
            case 6 -> scan(level, pos, distance, BumbliaryProduceScan::cocoa);
            case 7, 201 -> scan(level, pos, distance, BumbliaryProduceScan::frozen);
            case 8 -> scan(level, pos, distance, BumbliaryProduceScan::shroom);
            case 9, 105 -> scan(level, pos, distance, BumbliaryProduceScan::sandy);
            case 100 -> scan(level, pos, distance, BumbliaryProduceScan::clay);
            case 101 -> false; // rubber resin holes: not ported
            case 103 -> scan(level, pos, distance, BumbliaryProduceScan::soul);
            default -> scan(level, pos, distance, BumbliaryProduceScan::flower);
        };
    }

    /** Legacy: at least one non-bottom-neighbour side must be breathable air. */
    private static boolean hasBreathableNeighbour(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).isAir()) return true;
        }
        return false;
    }

    private static boolean scan(Level level, BlockPos center, int distance,
        java.util.function.Predicate<BlockState> host) {
        for (BlockPos pos : BlockPos.betweenClosed(
            center.offset(-distance, -distance, -distance),
            center.offset(distance, distance, distance))) {
            if (host.test(level.getBlockState(pos))) return true;
        }
        return false;
    }

    private static boolean water(BlockState state) {
        // Legacy BlockWaterlike accepts only water itself, not any fluid
        // (lava/mud must not satisfy the water-family queen).
        return state.getFluidState().is(FluidTags.WATER);
    }

    private static boolean netherWart(BlockState state) {
        return state.is(Blocks.NETHER_WART) || state.is(Blocks.WITHER_ROSE);
    }

    private static boolean endHost(BlockState state) {
        return state.is(Blocks.CHORUS_FLOWER) || state.is(Blocks.DRAGON_EGG);
    }

    private static boolean stone(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE)
            || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.MOSSY_STONE_BRICKS);
    }

    private static boolean cocoa(BlockState state) {
        return state.is(Blocks.COCOA);
    }

    private static boolean frozen(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.SNOW)
            || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE);
    }

    private static boolean shroom(BlockState state) {
        return state.is(Blocks.MYCELIUM) || state.is(Blocks.RED_MUSHROOM)
            || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM_BLOCK)
            || state.is(Blocks.BROWN_MUSHROOM_BLOCK);
    }

    private static boolean sandy(BlockState state) {
        return state.is(Blocks.CACTUS);
    }

    private static boolean clay(BlockState state) {
        return state.is(Blocks.CLAY);
    }

    private static boolean soul(BlockState state) {
        return state.is(Blocks.SOUL_SAND);
    }

    private static boolean flower(BlockState state) {
        return state.is(BlockTags.FLOWERS);
    }
}
