// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TransportGraphTest {
    @Test
    void nodeAndEdgeIdentityAreStableAndCanonical() {
        TransportNodeId west = node(-1, 64, 0);
        TransportNodeId east = node(1, 64, 0);

        assertTrue(west.compareTo(east) < 0);
        assertEquals("minecraft:overworld[-1,64,0]", west.toString());
        assertEquals(
            new TransportEdge(west, east),
            new TransportEdge(east, west)
        );
        assertThrows(IllegalArgumentException.class, () -> new TransportEdge(west, west));
    }

    @Test
    void topologySnapshotsAreDeterministicAcrossMutationOrder() {
        List<TransportNodeId> ids = List.of(
            node(0, 64, 0),
            node(1, 64, 0),
            node(2, 64, 0),
            node(3, 64, 0)
        );
        TransportGraph forward = graph(ids);
        forward.connect(ids.get(0), ids.get(1));
        forward.connect(ids.get(1), ids.get(2));
        forward.connect(ids.get(2), ids.get(3));

        TransportGraph reverse = graph(ids.reversed());
        reverse.connect(ids.get(3), ids.get(2));
        reverse.connect(ids.get(2), ids.get(1));
        reverse.connect(ids.get(1), ids.get(0));

        assertEquals(forward.nodes(), reverse.nodes());
        assertEquals(forward.edges(), reverse.edges());
        assertEquals(forward.components(), reverse.components());
        assertEquals(ids.get(0), forward.componentOf(ids.get(3)).orElseThrow().id());
        assertEquals(Set.copyOf(ids), forward.componentOf(ids.get(0)).orElseThrow().nodes());
        assertEquals(Set.of(ids.get(0), ids.get(2)), Set.of(
            forward.neighbors(ids.get(1)).first(),
            forward.neighbors(ids.get(1)).last()
        ));
        assertThrows(
            UnsupportedOperationException.class,
            () -> forward.nodes().add(node(9, 64, 0))
        );
    }

    @Test
    void actualMutationsAdvanceRevisionButIdempotentRequestsDoNot() {
        TransportNodeId first = node(0, 64, 0);
        TransportNodeId second = node(1, 64, 0);
        TransportGraph graph = new TransportGraph();

        assertTrue(graph.addNode(first));
        assertTrue(graph.addNode(second));
        assertTrue(graph.connect(first, second));
        assertEquals(3, graph.topologyRevision());
        assertFalse(graph.addNode(first));
        assertFalse(graph.connect(first, second));
        assertEquals(3, graph.topologyRevision());
        assertTrue(graph.disconnect(first, second));
        assertFalse(graph.disconnect(first, second));
        assertEquals(4, graph.topologyRevision());
    }

    @Test
    void disconnectingCycleAndBridgeEdgesUpdatesOnlyRequiredMembership() {
        TransportNodeId a = node(0, 64, 0);
        TransportNodeId b = node(1, 64, 0);
        TransportNodeId c = node(1, 64, 1);
        TransportNodeId tail = node(2, 64, 1);
        TransportGraph graph = graph(List.of(a, b, c, tail));
        graph.connect(a, b);
        graph.connect(b, c);
        graph.connect(c, a);
        graph.connect(c, tail);

        assertTrue(graph.disconnect(a, b));
        assertEquals(1, graph.componentCount());
        assertEquals(3, graph.edgeCount());
        assertTrue(graph.lastMutationTraversalCount() <= graph.nodeCount());

        assertTrue(graph.disconnect(c, tail));
        assertEquals(2, graph.componentCount());
        assertEquals(Set.of(a, b, c), graph.componentOf(a).orElseThrow().nodes());
        assertEquals(Set.of(tail), graph.componentOf(tail).orElseThrow().nodes());
    }

    @Test
    void removingAnArticulationNodePartitionsOnlyItsFormerComponent() {
        TransportNodeId a = node(0, 64, 0);
        TransportNodeId center = node(1, 64, 0);
        TransportNodeId b = node(2, 64, 0);
        TransportNodeId branch = node(1, 65, 0);
        TransportGraph graph = graph(List.of(a, center, b, branch));
        graph.connect(a, center);
        graph.connect(center, b);
        graph.connect(center, branch);
        graph.connect(a, b);

        for (int x = 100; x < 200; x++) {
            graph.addNode(node(x, 64, 0));
            if (x > 100) {
                graph.connect(node(x - 1, 64, 0), node(x, 64, 0));
            }
        }

        assertTrue(graph.removeNode(center));
        assertFalse(graph.containsNode(center));
        assertEquals(Set.of(a, b), graph.componentOf(a).orElseThrow().nodes());
        assertEquals(Set.of(branch), graph.componentOf(branch).orElseThrow().nodes());
        assertEquals(3, graph.lastMutationTraversalCount());
        assertEquals(2, graph.neighbors(a).size() + graph.neighbors(b).size());
        assertEquals(103, graph.nodeCount());
        assertEquals(3, graph.componentCount());
    }

    @Test
    void invalidConnectionsFailClosed() {
        TransportNodeId known = node(0, 64, 0);
        TransportNodeId missing = node(1, 64, 0);
        TransportNodeId nether = new TransportNodeId("minecraft:the_nether", 0, 64, 0);
        TransportGraph graph = graph(List.of(known, nether));

        assertThrows(IllegalArgumentException.class, () -> graph.connect(known, known));
        assertThrows(IllegalArgumentException.class, () -> graph.connect(known, missing));
        assertThrows(IllegalArgumentException.class, () -> graph.connect(known, nether));
        assertEquals(2, graph.componentCount());
        assertEquals(0, graph.edgeCount());
    }

    private static TransportGraph graph(List<TransportNodeId> nodes) {
        TransportGraph graph = new TransportGraph();
        nodes.forEach(graph::addNode);
        return graph;
    }

    private static TransportNodeId node(int x, int y, int z) {
        return new TransportNodeId("minecraft:overworld", x, y, z);
    }
}
