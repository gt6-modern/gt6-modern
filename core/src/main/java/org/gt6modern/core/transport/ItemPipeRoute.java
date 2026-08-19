// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.List;
import java.util.Objects;

/** Deterministic minimum-cost path from the entry pipe to one reachable pipe. */
public record ItemPipeRoute(
    TransportNodeId destination,
    long cost,
    List<TransportNodeId> path
) implements Comparable<ItemPipeRoute> {
    public ItemPipeRoute {
        Objects.requireNonNull(destination, "destination");
        path = List.copyOf(Objects.requireNonNull(path, "path"));
        if (cost < 0 || path.isEmpty() || !destination.equals(path.getLast())) {
            throw new IllegalArgumentException("Invalid item-pipe route");
        }
    }

    @Override
    public int compareTo(ItemPipeRoute other) {
        int comparison = Long.compare(cost, other.cost);
        return comparison != 0 ? comparison : destination.compareTo(other.destination);
    }
}
