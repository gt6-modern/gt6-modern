// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.TransportConnectionGeometry;

/**
 * Regression coverage for the queued neighborhood-refresh path of
 * {@code Gt6TransportNetworks}: since PR #171, {@code EntityPlaceEvent} and
 * {@code NeighborNotifyEvent} only enqueue positions into
 * {@code pendingRefreshes}, and the flush happens once per tick at
 * {@code LevelTickEvent.Post} (sorted, de-duplicated).
 *
 * <p>These tests go through the real {@code Level.setBlock} flow, so every
 * placement and neighbor change really enqueues into the pending set, and the
 * deferred {@code helper.succeedWhen(...)} checks only pass after the
 * end-of-tick flush has observed the final world state of the tick.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TransportNetworkRefreshGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /**
     * Two adjacent pipes placed in the same tick both queue refreshes (the
     * placed positions and their notified neighbours overlap in the pending
     * set). The single de-duplicated flush must leave them mutually connected.
     */
    @GameTest(template = EMPTY_TEMPLATE)
    public void sameTickAdjacentPlacementsConnectAfterFlush(GameTestHelper helper) {
        BlockPos first = BlockPos.ZERO;
        BlockPos second = first.east();
        var pipe = Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();

        // Same tick: both placements enqueue into pendingRefreshes before the flush.
        helper.setBlock(first, pipe);
        helper.setBlock(second, pipe);

        helper.succeedWhen(() -> {
            assertConnected(helper, first, Direction.EAST, second);
            assertConnected(helper, second, Direction.WEST, first);
        });
    }

    /**
     * A pipe placed and its neighbour removed in the same tick: the flush must
     * observe the post-removal world state, so the surviving pipe ends up with
     * no dangling connection toward the removed position.
     */
    @GameTest(template = EMPTY_TEMPLATE)
    public void sameTickPlaceThenRemoveLeavesNoDanglingConnection(GameTestHelper helper) {
        BlockPos survivor = BlockPos.ZERO;
        BlockPos removed = survivor.east();
        var pipe = Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();

        helper.setBlock(survivor, pipe);
        helper.setBlock(removed, pipe);
        // Same tick as the placements: this removal enqueues its own refresh,
        // and the flush must run after the world already reflects the removal.
        helper.setBlock(removed, Blocks.AIR.defaultBlockState());

        helper.succeedWhen(() -> {
            helper.assertBlockState(
                removed,
                state -> state.isAir(),
                () -> "Pipe at " + removed + " should be removed"
            );
            helper.assertBlockState(
                survivor,
                state -> !state.getValue(TransportConnectionGeometry.property(Direction.EAST)),
                () -> "Surviving pipe at " + survivor
                    + " must not keep a dangling connection toward removed " + removed
            );
        });
    }

    /**
     * A queued refresh caused by a later neighbour change must not disturb an
     * already-settled pipe: after the flush and across several ticks the state
     * stays stable (no second, wrong refresh corrupting connections).
     */
    @GameTest(template = EMPTY_TEMPLATE)
    public void queuedRefreshStaysStableAcrossTicks(GameTestHelper helper) {
        BlockPos pipePos = BlockPos.ZERO;
        BlockPos stonePos = pipePos.east();
        var pipe = Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();

        helper.setBlock(pipePos, pipe);
        // A later neighbour change (non-transport block) queues another
        // refresh for the pipe position via NeighborNotifyEvent.
        helper.setBlock(stonePos, Blocks.STONE.defaultBlockState());

        helper.succeedWhen(() -> {
            helper.assertBlockState(
                pipePos,
                TransportNetworkRefreshGameTests::isPipe,
                () -> "Pipe at " + pipePos + " must survive the queued refresh"
            );
            helper.assertBlockState(
                pipePos,
                state -> !state.getValue(TransportConnectionGeometry.property(Direction.EAST)),
                () -> "Pipe at " + pipePos + " must not connect to stone at " + stonePos
            );
        });
        // After the deferred checks pass, keep observing for several more
        // ticks: repeated flushes must not flip the state back.
        helper.runAfterDelay(10, () -> {
            helper.assertBlockState(
                pipePos,
                state -> isPipe(state)
                    && !state.getValue(TransportConnectionGeometry.property(Direction.EAST)),
                () -> "Pipe at " + pipePos + " must stay stable across later ticks"
            );
            helper.succeed();
        });
    }

    private static boolean isPipe(BlockState state) {
        return state.is(Gt6Blocks.BRASS_ITEM_PIPE.get());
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
