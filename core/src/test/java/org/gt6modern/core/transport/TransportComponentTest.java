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
        assertEquals(smallest, component.id());
        assertThrows(IllegalArgumentException.class,
                () -> new TransportComponent(node(2), new TreeSet<>(nodes)),
                "identity must equal the smallest node");
    }

    @Test
    void nullsAndEmptySetAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new TransportComponent(null, new TreeSet<>(Set.of(node(1)))));
        assertThrows(NullPointerException.class, () -> new TransportComponent(node(1), null));
        assertThrows(IllegalArgumentException.class,
                () -> new TransportComponent(node(1), new TreeSet<>()));
    }

    @Test
    void nodesAreSortedDefensivelyCopiedAndImmutable() {
        TreeSet<TransportNodeId> source = new TreeSet<>();
        source.add(node(3));
        source.add(node(1));
        source.add(node(2));
        TransportComponent component = new TransportComponent(node(1), source);
        assertEquals(node(1), component.nodes().first());
        assertEquals(node(3), component.nodes().last());
        source.clear();
        assertEquals(3, component.nodes().size(), "defensive copy keeps the snapshot");
        assertThrows(UnsupportedOperationException.class, () -> component.nodes().add(node(0)));
    }

    @Test
    void compareToUsesTheCanonicalIdentity() {
        TransportComponent low = new TransportComponent(node(1), new TreeSet<>(Set.of(node(1), node(2))));
        TransportComponent high = new TransportComponent(node(5), new TreeSet<>(Set.of(node(5), node(6))));
        assertTrue(low.compareTo(high) < 0);
        assertTrue(high.compareTo(low) > 0);
        assertEquals(0, low.compareTo(low));
    }
}
