// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link TransportComponent} (zero test references): the D036 immutable,
 * deterministic connected-component snapshot whose identity is its smallest node. */
class TransportComponentTest {
    private static TransportNodeId node(int x) {
        return new TransportNodeId("minecraft:overworld", x, 0, 0);
    }

    @Test
    void identityMustBeTheSmallestNode() {
        TransportNodeId smallest = node(1);
        Set<TransportNodeId> nodes = Set.of(smallest, node(2));
        TransportComponent component = new TransportComponent(smallest, new TreeSet<>(nodes));
        assertEquals(smallest, component.id(), "identity is the smallest node");
        assertThrows(IllegalArgumentException.class,
                () -> new TransportComponent(node(2), new TreeSet<>(nodes)),
                "identity must equal the smallest node");
    }

    @Test
    void nullsAndEmptySetAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new TransportComponent(null, new TreeSet<>(Set.of(node(1)))),
                "null identity is rejected");
        assertThrows(NullPointerException.class, () -> new TransportComponent(node(1), null),
                "null node set is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new TransportComponent(node(1), new TreeSet<>()),
                "an empty node set is rejected");
    }

    @Test
    void nodesAreSortedDefensivelyCopiedAndImmutable() {
        TreeSet<TransportNodeId> source = new TreeSet<>();
        source.add(node(3));
        source.add(node(1));
        source.add(node(2));
        TransportComponent component = new TransportComponent(node(1), source);
        assertEquals(node(1), component.nodes().first(), "first node is the smallest");
        assertEquals(node(3), component.nodes().last(), "last node is the largest");
        source.clear();
        // Full membership, not just the size: an interior node replaced after the defensive copy
        // would keep the size at 3 and still pass a size check.
        assertEquals(new TreeSet<>(Set.of(node(1), node(2), node(3))), component.nodes(),
                "defensive copy keeps exactly the original three nodes");
        assertThrows(UnsupportedOperationException.class, () -> component.nodes().add(node(0)),
                "the published node view is immutable");
    }

    @Test
    void compareToUsesTheCanonicalIdentity() {
        TransportComponent low = new TransportComponent(node(1), new TreeSet<>(Set.of(node(1), node(2))));
        TransportComponent high = new TransportComponent(node(5), new TreeSet<>(Set.of(node(5), node(6))));
        assertTrue(low.compareTo(high) < 0, "the component with the smaller identity sorts first");
        assertTrue(high.compareTo(low) > 0, "the ordering is antisymmetric");
        assertEquals(0, low.compareTo(low), "a component compares equal to itself");
    }
}
