// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;

/** Canonically ordered undirected physical connection between two nodes. */
public record TransportEdge(
    TransportNodeId first,
    TransportNodeId second
) implements Comparable<TransportEdge> {
    public TransportEdge {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        if (first.equals(second)) {
            throw new IllegalArgumentException("A transport edge requires two nodes");
        }
        if (first.compareTo(second) > 0) {
            TransportNodeId swap = first;
            first = second;
            second = swap;
        }
    }

    public static TransportEdge between(TransportNodeId first, TransportNodeId second) {
        return new TransportEdge(first, second);
    }

    @Override
    public int compareTo(TransportEdge other) {
        int comparison = first.compareTo(other.first);
        return comparison != 0 ? comparison : second.compareTo(other.second);
    }
}
