// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class ItemPipeRoutingTest {
    private static final String DIMENSION = "minecraft:overworld";

    @Test
    void routesAreOrderedByLegacyStepCostThenStableNodeIdentity() {
        TransportNodeId source = node(0, 0);
        TransportNodeId east = node(1, 0);
        TransportNodeId south = node(0, 1);
        TransportNodeId far = node(2, 0);
        NavigableSet<TransportNodeId> component = set(source, east, south, far);
        NavigableSet<TransportEdge> edges = edgeSet(
            TransportEdge.between(source, east),
            TransportEdge.between(source, south),
            TransportEdge.between(east, far)
        );

        var routes = ItemPipeRouting.routes(
            source,
            component,
            edges,
            Map.of(source, 32_768L, east, 32_768L, south, 32_768L, far, 32_768L)
        );

        assertEquals(source, routes.get(0).destination());
        assertEquals(32_768, routes.get(0).cost());
        assertEquals(south, routes.get(1).destination());
        assertEquals(east, routes.get(2).destination());
        assertEquals(98_304, routes.get(3).cost());
        assertEquals(java.util.List.of(source, east, far), routes.get(3).path());
    }

    @Test
    void capacityBlockedPipeRemovesItsDownstreamRoute() {
        TransportNodeId source = node(0, 0);
        TransportNodeId middle = node(1, 0);
        TransportNodeId end = node(2, 0);

        var routes = ItemPipeRouting.routes(
            source,
            set(source, middle, end),
            edgeSet(
                TransportEdge.between(source, middle),
                TransportEdge.between(middle, end)
            ),
            Map.of(source, 32_768L, end, 32_768L)
        );

        assertEquals(1, routes.size());
        assertEquals(source, routes.getFirst().destination());
    }

    @Test
    void absentSourceReturnsNoRouteAndNegativeCostFailsClosed() {
        TransportNodeId source = node(0, 0);
        assertTrue(ItemPipeRouting.routes(
            source,
            set(source),
            edgeSet(),
            Map.of()
        ).isEmpty());
        assertThrows(
            IllegalArgumentException.class,
            () -> ItemPipeRouting.routes(
                source,
                set(source),
                edgeSet(),
                Map.of(source, -1L)
            )
        );
    }

    @Test
    void zeroCostEdgesDoNotCreatePredecessorCycles() {
        TransportNodeId source = node(0, 0);
        TransportNodeId east = node(1, 0);
        TransportNodeId south = node(0, 1);
        TransportNodeId far = node(1, 1);

        var routes = ItemPipeRouting.routes(
            source,
            set(source, east, south, far),
            edgeSet(
                TransportEdge.between(source, east),
                TransportEdge.between(source, south),
                TransportEdge.between(east, far),
                TransportEdge.between(south, far)
            ),
            Map.of(source, 0L, east, 0L, south, 0L, far, 0L)
        );

        assertEquals(4, routes.size());
        for (var route : routes) {
            assertEquals(source, route.path().getFirst(), "paths must start at the source");
            assertEquals(route.destination(), route.path().getLast(), "paths must end at destination");
            assertEquals(0L, route.cost());
        }
        assertEquals(java.util.List.of(source), routes.getFirst().path());
        // Every node is visited at most once on each returned path: a predecessor cycle would
        // previously loop forever while materializing the path here.
        for (var route : routes) {
            assertEquals(route.path().stream().distinct().count(), route.path().size());
        }
    }

    @Test
    void positiveCostTieBreakStillPrefersTheLowerNodeIdentity() {
        TransportNodeId source = node(0, 0);
        TransportNodeId south = node(0, 1);
        TransportNodeId east = node(1, 0);
        TransportNodeId corner = node(1, 1);

        var routes = ItemPipeRouting.routes(
            source,
            set(source, south, east, corner),
            edgeSet(
                TransportEdge.between(source, south),
                TransportEdge.between(source, east),
                TransportEdge.between(south, corner),
                TransportEdge.between(east, corner)
            ),
            Map.of(source, 1L, south, 1L, east, 1L, corner, 1L)
        );

        var cornerRoute = routes.stream()
            .filter(route -> route.destination().equals(corner))
            .findFirst()
            .orElseThrow();
        assertEquals(3L, cornerRoute.cost());
        // Tie between the two equal-cost predecessors resolves to the lower node identity.
        assertEquals(java.util.List.of(source, south, corner), cornerRoute.path());
    }

    private static TransportNodeId node(int x, int z) {
        return new TransportNodeId(DIMENSION, x, 0, z);
    }

    @SafeVarargs
    private static <T extends Comparable<? super T>> NavigableSet<T> set(T... values) {
        return new TreeSet<>(java.util.List.of(values));
    }

    private static NavigableSet<TransportEdge> edgeSet(TransportEdge... values) {
        return new TreeSet<>(java.util.List.of(values));
    }
}
