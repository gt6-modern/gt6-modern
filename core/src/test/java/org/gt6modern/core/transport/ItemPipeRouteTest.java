// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link ItemPipeRoute} (zero test references): its compact-constructor
 * invariants and deterministic minimum-cost ordering. Route ordering decides item-pipe delivery, so
 * the compareTo contract (cost, then destination) is pinned. */
class ItemPipeRouteTest {
    private static TransportNodeId node(int x) {
        return new TransportNodeId("minecraft:overworld", x, 0, 0);
    }

    private static ItemPipeRoute route(long cost, TransportNodeId destination, TransportNodeId... path) {
        return new ItemPipeRoute(destination, cost, List.of(path));
    }

    @Test
    void validRouteKeepsCostDestinationAndPath() {
        TransportNodeId start = node(0), destination = node(1);
        ItemPipeRoute route = route(5L, destination, start, destination);
        assertEquals(5L, route.cost());
        assertEquals(destination, route.destination());
        assertEquals(List.of(start, destination), route.path());
    }

    @Test
    void pathIsDefensivelyCopiedAndImmutable() {
        TransportNodeId start = node(0), destination = node(1);
        List<TransportNodeId> source = new ArrayList<>(List.of(start, destination));
        ItemPipeRoute route = new ItemPipeRoute(destination, 1L, source);
        source.clear();
        assertEquals(List.of(start, destination), route.path());
        assertThrows(UnsupportedOperationException.class, () -> route.path().add(start));
    }

    @Test
    void nullInputsAreRejected() {
        assertThrows(NullPointerException.class, () -> new ItemPipeRoute(null, 0L, List.of(node(0))));
        assertThrows(NullPointerException.class, () -> new ItemPipeRoute(node(0), 0L, null));
    }

    @Test
    void negativeCostIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> route(-1L, node(0), node(0)));
    }

    @Test
    void emptyPathIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ItemPipeRoute(node(0), 0L, List.of()));
    }

    @Test
    void destinationMustBeTheLastPathNode() {
        assertThrows(IllegalArgumentException.class, () -> route(1L, node(2), node(0), node(1)));
        assertThrows(IllegalArgumentException.class, () -> route(1L, node(1), node(0), node(1), node(2)));
    }

    @Test
    void compareToOrdersByCostThenDestination() {
        ItemPipeRoute expensive = route(9L, node(1), node(0), node(1));
        ItemPipeRoute cheapFar = route(2L, node(3), node(0), node(3));
        ItemPipeRoute cheapNear = route(2L, node(1), node(0), node(1));
        assertTrue(expensive.compareTo(cheapFar) > 0, "higher cost sorts later");
        assertTrue(cheapFar.compareTo(expensive) < 0);
        assertTrue(cheapFar.compareTo(cheapNear) > 0, "equal cost sorts by destination");
        assertEquals(0, cheapNear.compareTo(route(2L, node(1), node(9), node(1))));
    }
}
