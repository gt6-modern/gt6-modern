// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Collections;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.TreeSet;

/** Immutable deterministic snapshot of one connected transport component. */
public record TransportComponent(
    TransportNodeId id,
    NavigableSet<TransportNodeId> nodes
) implements Comparable<TransportComponent> {
    public TransportComponent {
        Objects.requireNonNull(id, "id");
        TreeSet<TransportNodeId> copy = new TreeSet<>(Objects.requireNonNull(nodes, "nodes"));
        if (copy.isEmpty()) {
            throw new IllegalArgumentException("A transport component cannot be empty");
        }
        if (!id.equals(copy.first())) {
            throw new IllegalArgumentException("Component identity must be its smallest node");
        }
        nodes = Collections.unmodifiableNavigableSet(copy);
    }

    @Override
    public int compareTo(TransportComponent other) {
        return id.compareTo(other.id);
    }
}
