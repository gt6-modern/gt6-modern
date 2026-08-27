// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.TransportConnectionGeometry;

/**
 * Integration coverage for transport pipe connection refresh on placement.
 *
 * <p>These run through the real {@code Level.setBlock} placement flow, so they reproduce the
 * neighbour-refresh bug that {@code onPlace} used to swallow: {@code refreshConnections} mutates
 * this block's state via {@code setBlock(UPDATE_CLIENTS)}, which makes the placement's own
 * {@code markAndNotifyBlock} skip its neighbour pass, so an existing neighbour never connected back.
 */
@GameTestHolder("gt6modern")
public final class TransportConnectionGameTests {
    private static final String EMPTY_TEMPLATE =
        "itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void itemPipeConnectsToExistingNeighbourOnPlace(GameTestHelper helper) {
        BlockPos existing = BlockPos.ZERO;
        BlockPos placed = existing.east();
        var pipe = Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();

        // An existing pipe already sits in the world.
        helper.setBlock(existing, pipe);
        // A new pipe is placed directly adjacent to it.
        helper.setBlock(placed, pipe);

        // The existing pipe must refresh its own connection toward the newly placed pipe.
        // Before the fix this stayed false: onPlace's setBlock(UPDATE_CLIENTS) made the placement's
        // markAndNotifyBlock skip its neighbour pass, so the existing pipe never connected back.
        Predicate<BlockState> existingConnectsEast =
            state -> state.getValue(TransportConnectionGeometry.property(Direction.EAST));
        helper.assertBlockState(
            existing,
            existingConnectsEast,
            () -> "Existing pipe at " + existing + " should connect to the newly placed pipe at " + placed
        );

        // The newly placed pipe connects back to the existing one.
        Predicate<BlockState> placedConnectsWest =
            state -> state.getValue(TransportConnectionGeometry.property(Direction.WEST));
        helper.assertBlockState(
            placed,
            placedConnectsWest,
            () -> "Placed pipe at " + placed + " should connect to the existing pipe at " + existing
        );
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void itemPipeConnectsWhenPlacedBeforeItsEastNeighbour(GameTestHelper helper) {
        BlockPos placed = BlockPos.ZERO;
        BlockPos existing = placed.east();
        var pipe = Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();

        helper.setBlock(existing, pipe);
        helper.setBlock(placed, pipe);

        assertConnected(helper, existing, Direction.WEST, placed);
        assertConnected(helper, placed, Direction.EAST, existing);
        helper.succeed();
    }

    private static void assertConnected(
        GameTestHelper helper,
        BlockPos source,
        Direction direction,
        BlockPos target
    ) {
        helper.assertBlockState(
            source,
            state -> state.getValue(TransportConnectionGeometry.property(direction)),
            () -> "Pipe at " + source + " should connect " + direction + " to pipe at " + target
        );
    }
}
