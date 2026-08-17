// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

class TransportLevelGraphTest {
    @Test
    void placeMapsAdjacentHostsToNodesAndOneReciprocalEdge() {
        TransportLevelGraph levelGraph = graph();
        MutableHost first = new MutableHost();
        MutableHost second = new MutableHost();

        levelGraph.place(BlockPos.ZERO, first);
        levelGraph.place(BlockPos.ZERO.east(), second);

        assertEquals(2, levelGraph.nodeCount());
        assertEquals(1, levelGraph.edgeCount());
        assertEquals(1, levelGraph.componentCount());
        assertEquals("minecraft:overworld", levelGraph.dimensionId().toString());
    }

    @Test
    void removeDetachesTheNodeWithoutTouchingAnUnrelatedChunk() {
        TransportLevelGraph levelGraph = graph();
        BlockPos first = BlockPos.ZERO;
        BlockPos second = first.east();
        BlockPos far = new BlockPos(64, 0, 0);
        levelGraph.place(first, new MutableHost());
        levelGraph.place(second, new MutableHost());
        levelGraph.place(far, new MutableHost());

        assertTrue(levelGraph.remove(second));

        assertFalse(levelGraph.contains(second));
        assertTrue(levelGraph.contains(first));
        assertTrue(levelGraph.contains(far));
        assertEquals(2, levelGraph.nodeCount());
        assertEquals(0, levelGraph.edgeCount());
        assertEquals(1, levelGraph.lastLifecycleNodeVisits());
    }

    @Test
    void neighborChangeReevaluatesOnlyTheLocalSevenPositions() {
        TransportLevelGraph levelGraph = graph();
        BlockPos firstPosition = BlockPos.ZERO;
        BlockPos secondPosition = firstPosition.east();
        MutableHost first = new MutableHost();
        MutableHost second = new MutableHost();
        levelGraph.place(firstPosition, first);
        levelGraph.place(secondPosition, second);
        levelGraph.place(new BlockPos(100, 0, 0), new MutableHost());
        assertEquals(1, levelGraph.edgeCount());

        first.close(Direction.EAST);
        levelGraph.neighborChanged(firstPosition);
        assertEquals(0, levelGraph.edgeCount());
        assertTrue(levelGraph.lastLifecycleNodeVisits() <= 7);

        first.open(Direction.EAST);
        levelGraph.neighborChanged(firstPosition);
        assertEquals(1, levelGraph.edgeCount());
        assertTrue(levelGraph.lastLifecycleNodeVisits() <= 7);
    }

    @Test
    void chunkLoadReconcilesOnlyExplicitBlockEntityHosts() {
        TransportLevelGraph levelGraph = graph();
        ChunkPos chunk = new ChunkPos(0, 0);
        BlockPos first = new BlockPos(1, 20, 1);
        BlockPos second = first.east();

        levelGraph.chunkLoaded(
            chunk,
            Map.of(first, new MutableHost(), second, new MutableHost())
        );
        assertEquals(2, levelGraph.nodeCount());
        assertEquals(1, levelGraph.edgeCount());
        assertEquals(2, levelGraph.lastLifecycleNodeVisits());

        levelGraph.chunkLoaded(chunk, Map.of(second, new MutableHost()));
        assertFalse(levelGraph.contains(first));
        assertTrue(levelGraph.contains(second));
        assertEquals(1, levelGraph.nodeCount());
        assertThrows(
            IllegalArgumentException.class,
            () -> levelGraph.chunkLoaded(chunk, Map.of(new BlockPos(32, 0, 0), new MutableHost()))
        );
    }

    @Test
    void chunkUnloadUsesTheChunkIndexAndPreservesOtherChunks() {
        TransportLevelGraph levelGraph = graph();
        ChunkPos firstChunk = new ChunkPos(0, 0);
        ChunkPos otherChunk = new ChunkPos(3, 0);
        levelGraph.chunkLoaded(
            firstChunk,
            Map.of(BlockPos.ZERO, new MutableHost(), BlockPos.ZERO.east(), new MutableHost())
        );
        levelGraph.chunkLoaded(
            otherChunk,
            Map.of(new BlockPos(48, 0, 0), new MutableHost())
        );

        levelGraph.chunkUnloaded(firstChunk);

        assertEquals(1, levelGraph.nodeCount());
        assertTrue(levelGraph.contains(new BlockPos(48, 0, 0)));
        assertEquals(2, levelGraph.lastLifecycleNodeVisits());
    }

    @Test
    void worldReloadStartsEmptyAndRebuildsFromSubsequentChunkLoads() {
        ChunkPos chunk = new ChunkPos(0, 0);
        BlockPos first = BlockPos.ZERO;
        BlockPos second = first.east();
        Map<BlockPos, MutableHost> snapshot = Map.of(
            first,
            new MutableHost(),
            second,
            new MutableHost()
        );
        TransportLevelGraph oldWorld = graph();
        oldWorld.chunkLoaded(chunk, snapshot);
        long oldRevision = oldWorld.topologyRevision();

        TransportLevelGraph reloadedWorld = graph();
        assertEquals(0, reloadedWorld.nodeCount());
        reloadedWorld.chunkLoaded(chunk, snapshot);

        assertEquals(oldWorld.nodes(), reloadedWorld.nodes());
        assertEquals(oldWorld.edges(), reloadedWorld.edges());
        assertNotEquals(0, oldRevision);
        assertEquals(2, reloadedWorld.nodeCount());
        assertEquals(1, reloadedWorld.edgeCount());
    }

    private static TransportLevelGraph graph() {
        return new TransportLevelGraph("minecraft:overworld");
    }

    private static final class MutableHost implements TransportNodeHost {
        private final EnumSet<Direction> openSides = EnumSet.allOf(Direction.class);

        @Override
        public boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
            return openSides.contains(side) && neighbor instanceof MutableHost;
        }

        private void close(Direction side) {
            openSides.remove(side);
        }

        private void open(Direction side) {
            openSides.add(side);
        }
    }
}
