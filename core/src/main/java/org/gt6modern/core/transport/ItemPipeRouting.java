// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.TreeSet;

/** Pure Dijkstra routing for weighted item-pipe components. */
public final class ItemPipeRouting {
    private ItemPipeRouting() {
    }

    public static List<ItemPipeRoute> routes(
        TransportNodeId source,
        NavigableSet<TransportNodeId> component,
        NavigableSet<TransportEdge> edges,
        Map<TransportNodeId, Long> availableStepCosts
    ) {
        Objects.requireNonNull(source, "source");
        component = new TreeSet<>(Objects.requireNonNull(component, "component"));
        edges = new TreeSet<>(Objects.requireNonNull(edges, "edges"));
        availableStepCosts = Map.copyOf(Objects.requireNonNull(
            availableStepCosts,
            "availableStepCosts"
        ));
        if (!component.contains(source) || !availableStepCosts.containsKey(source)) {
            return List.of();
        }

        Map<TransportNodeId, List<TransportNodeId>> neighbors = new HashMap<>();
        for (TransportNodeId node : component) {
            neighbors.put(node, new ArrayList<>());
        }
        for (TransportEdge edge : edges) {
            if (component.contains(edge.first()) && component.contains(edge.second())) {
                neighbors.get(edge.first()).add(edge.second());
                neighbors.get(edge.second()).add(edge.first());
            }
        }
        neighbors.values().forEach(list -> list.sort(TransportNodeId::compareTo));

        Map<TransportNodeId, Long> distances = new HashMap<>();
        Map<TransportNodeId, TransportNodeId> previous = new HashMap<>();
        PriorityQueue<Distance> queue = new PriorityQueue<>();
        long sourceCost = requireStepCost(availableStepCosts.get(source), source);
        distances.put(source, sourceCost);
        queue.add(new Distance(source, sourceCost));
        while (!queue.isEmpty()) {
            Distance current = queue.remove();
            if (current.cost() != distances.getOrDefault(current.node(), Long.MAX_VALUE)) {
                continue;
            }
            for (TransportNodeId neighbor : neighbors.get(current.node())) {
                Long step = availableStepCosts.get(neighbor);
                if (step == null) {
                    continue;
                }
                long candidate = Math.addExact(
                    current.cost(),
                    requireStepCost(step, neighbor)
                );
                long known = distances.getOrDefault(neighbor, Long.MAX_VALUE);
                TransportNodeId knownPrevious = previous.get(neighbor);
                if (candidate < known || (candidate == known
                    && (knownPrevious == null || current.node().compareTo(knownPrevious) < 0))) {
                    distances.put(neighbor, candidate);
                    previous.put(neighbor, current.node());
                    queue.add(new Distance(neighbor, candidate));
                }
            }
        }

        List<ItemPipeRoute> routes = new ArrayList<>();
        for (Map.Entry<TransportNodeId, Long> entry : distances.entrySet()) {
            routes.add(new ItemPipeRoute(
                entry.getKey(),
                entry.getValue(),
                path(source, entry.getKey(), previous)
            ));
        }
        routes.sort(ItemPipeRoute::compareTo);
        return List.copyOf(routes);
    }

    private static List<TransportNodeId> path(
        TransportNodeId source,
        TransportNodeId destination,
        Map<TransportNodeId, TransportNodeId> previous
    ) {
        List<TransportNodeId> reversed = new ArrayList<>();
        TransportNodeId current = destination;
        while (current != null) {
            reversed.add(current);
            if (current.equals(source)) {
                break;
            }
            current = previous.get(current);
        }
        if (!reversed.getLast().equals(source)) {
            throw new IllegalStateException("Route predecessor chain does not reach source");
        }
        java.util.Collections.reverse(reversed);
        return List.copyOf(reversed);
    }

    private static long requireStepCost(long cost, TransportNodeId node) {
        if (cost < 0) {
            throw new IllegalArgumentException("Negative item-pipe cost for " + node);
        }
        return cost;
    }

    private record Distance(TransportNodeId node, long cost)
            implements Comparable<Distance> {
        @Override
        public int compareTo(Distance other) {
            int comparison = Long.compare(cost, other.cost);
            return comparison != 0 ? comparison : node.compareTo(other.node);
        }
    }
}
