// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Edge-case coverage for {@link ItemPipeRouting} that the existing ordering/capacity test does not
 * reach: input guards, negative costs, edges outside the component, isolated nodes and the
 * equal-cost predecessor tie-break. */
class ItemPipeRoutingEdgeCaseTest {
    private static TransportNodeId node(int x, int z) {
        return new TransportNodeId("minecraft:overworld", x, 0, z);
    }

    private static NavigableSet<TransportNodeId> set(TransportNodeId... nodes) {
        return new TreeSet<>(List.of(nodes));
    }

    private static NavigableSet<TransportEdge> edgeSet(TransportEdge... edges) {
        return new TreeSet<>(List.of(edges));
    }

    @Test
    void sourceWithoutAStepCostYieldsNoRoutes() {
        var source = node(0, 0);
        var other = node(1, 0);
        assertEquals(List.of(), ItemPipeRouting.routes(source, set(source), edgeSet(),
                Map.of(other, 1L)), "source without a step cost");
    }

    @Test
    void nullArgumentsAreRejected() {
        var source = node(0, 0);
        assertThrows(NullPointerException.class, () -> ItemPipeRouting.routes(null, set(source),
                edgeSet(), Map.of(source, 1L)));
        assertThrows(NullPointerException.class, () -> ItemPipeRouting.routes(source, null,
                edgeSet(), Map.of(source, 1L)));
        assertThrows(NullPointerException.class, () -> ItemPipeRouting.routes(source, set(source),
                null, Map.of(source, 1L)));
        assertThrows(NullPointerException.class, () -> ItemPipeRouting.routes(source, set(source),
                edgeSet(), null));
    }

    @Test
    void negativeStepCostsAreRejected() {
        var source = node(0, 0);
        var east = node(1, 0);
        assertThrows(IllegalArgumentException.class, () -> ItemPipeRouting.routes(source,
                set(source, east), edgeSet(TransportEdge.between(source, east)),
                Map.of(source, 1L, east, -1L)));
    }

    @Test
    void edgesOutsideTheComponentAreIgnoredAndIsolatedNodesRouteOnlyToThemselves() {
        var source = node(0, 0);
        var outsider = node(1, 0);
        var routes = ItemPipeRouting.routes(source, set(source),
                edgeSet(TransportEdge.between(source, outsider)), Map.of(source, 5L, outsider, 5L));
        assertEquals(1, routes.size(), "only the source is reachable inside the component");
        assertEquals(source, routes.get(0).destination());
        assertEquals(List.of(source), routes.get(0).path());
    }

    @Test
    void equalCostRoutesPreferTheSmallerPredecessor() {
        var source = node(0, 0);
        var a = node(1, 0);
        var b = node(0, 1);
        var target = node(1, 1);
        var routes = ItemPipeRouting.routes(source, set(source, a, b, target),
                edgeSet(TransportEdge.between(source, a), TransportEdge.between(source, b),
                        TransportEdge.between(a, target), TransportEdge.between(b, target)),
                Map.of(source, 1L, a, 1L, b, 1L, target, 1L));
        var toTarget = routes.stream().filter(route -> route.destination().equals(target))
                .findFirst().orElseThrow();
        // TransportNodeId orders by dimension, then x, then y, then z, so b=(0,1) precedes a=(1,0).
        assertEquals(List.of(source, b, target), toTarget.path(),
                "equal-cost routes must pick the smaller predecessor id: b=(0,1) before a=(1,0)");
        assertEquals(3L, toTarget.cost());
    }
}
