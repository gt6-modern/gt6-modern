// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * D187: the three bee blocks render a directional machine body, so they carry the same
 * horizontal facing a player expects from every other machine.
 *
 * <p>The legacy rows declare face-specific IO ({@code NBT_INV_SIDE_IN = SBIT_U|SBIT_L} with
 * {@code SIDE_LEFT} as the auto-input side, {@code SIDE_RIGHT}/{@code SIDE_TOP} for output and
 * tank) - those side names only mean something on a block that has a front. The imported art
 * is directional too: {@code colored/front}, {@code back}, {@code left} and {@code right} are
 * four different sprites. Without a facing property the model hardcoded {@code front} onto the
 * north face, so a machine placed facing any other way showed its back, and the legacy side
 * semantics had no modern counterpart.</p>
 *
 * <p>Only the horizontal four are allowed: the legacy machine body never faces up or down, and
 * its IO table has no {@code SIDE_TOP}-as-front case.</p>
 */
public interface HorizontalMachineFacing {

    /** Default facing for a freshly placed machine, matching the legacy default side. */
    Direction DEFAULT_FACING = Direction.NORTH;

    /** Facing chosen by the placement context (the direction the player is looking). */
    static Direction facingFor(BlockPlaceContext context) {
        return context.getHorizontalDirection().getOpposite();
    }

    /** Adds {@code facing} to the block's state definition. */
    static void defineFacing(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }
}
