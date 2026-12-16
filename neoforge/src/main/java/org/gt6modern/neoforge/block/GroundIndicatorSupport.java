// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared geometry and liquid-contact rule of the low ground indicator blocks: surface
 * rocks, nether racks and stone-layer indicator rocks all sit in the same 8x4x8 box
 * and are removed by a liquid touching any face except the supported bottom.
 */
public final class GroundIndicatorSupport {
    /** The one outline every low ground indicator uses (8x4x8 box, quarter-block tall). */
    public static final VoxelShape OUTLINE = Block.box(4.0, 0.0, 4.0, 12.0, 4.0, 12.0);

    private static final Direction[] LIQUID_NEIGHBOR_DIRECTIONS = {
        Direction.UP,
        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST
    };

    private GroundIndicatorSupport() {
    }

    /** True when any face except the supported bottom touches a non-empty fluid. */
    public static boolean hasLiquidNeighbor(BlockGetter level, BlockPos pos) {
        for (Direction direction : LIQUID_NEIGHBOR_DIRECTIONS) {
            if (!level.getFluidState(pos.relative(direction)).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
