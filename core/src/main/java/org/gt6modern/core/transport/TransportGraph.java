// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Mutable server-thread transport topology with deterministic snapshots.
 *
 * <p>Additions merge only the two touched components. Edge and node removals
 * traverse only their former component, so a topology mutation never scans an
 * unrelated network. Transfer family, direction, capacity and flow are later
 * layers and deliberately do not belong to this structural graph.</p>
 */
public final class TransportGraph {
    private final Map<TransportNodeId, NodeState> nodesById = new HashMap<>();
    private final NavigableMap<TransportNodeId, ComponentState> componentsById =
        new TreeMap<>();
    private int edgeCount;
    private long topologyRevision;
    private int lastMutationTraversalCount;

    public boolean addNode(TransportNodeId id) {
        Objects.requireNonNull(id, "id");
        lastMutationTraversalCount = 0;
        if (nodesById.containsKey(id)) {
            return false;
        }
        NodeState node = new NodeState(id);
        ComponentState component = new ComponentState(new TreeSet<>(List.of(id)));
        node.component = component;
        nodesById.put(id, node);
        componentsById.put(id, component);
        topologyRevision++;
        return true;
    }

    public boolean removeNode(TransportNodeId id) {
        Objects.requireNonNull(id, "id");
        lastMutationTraversalCount = 0;
        NodeState removed = nodesById.get(id);
        if (removed == null) {
            return false;
        }

        ComponentState formerComponent = removed.component;
        NavigableSet<TransportNodeId> remaining = new TreeSet<>(formerComponent.members);
        remaining.remove(id);
        componentsById.remove(formerComponent.id());
        for (TransportNodeId neighborId : List.copyOf(removed.neighbors)) {
            nodesById.get(neighborId).neighbors.remove(id);
        }
        edgeCount -= removed.neighbors.size();
        nodesById.remove(id);
        if (!remaining.isEmpty()) {
            rebuildFormerComponent(formerComponent, remaining);
        }
        topologyRevision++;
        return true;
    }

    public boolean connect(TransportNodeId first, TransportNodeId second) {
        validateConnection(first, second);
        lastMutationTraversalCount = 0;
        NodeState firstNode = requireNode(first);
        NodeState secondNode = requireNode(second);
        if (!firstNode.neighbors.add(second)) {
            return false;
        }
        secondNode.neighbors.add(first);
        edgeCount++;
        if (firstNode.component != secondNode.component) {
            merge(firstNode.component, secondNode.component);
        }
        topologyRevision++;
        return true;
    }

    public boolean disconnect(TransportNodeId first, TransportNodeId second) {
        validateConnection(first, second);
        lastMutationTraversalCount = 0;
        NodeState firstNode = requireNode(first);
        NodeState secondNode = requireNode(second);
        if (!firstNode.neighbors.remove(second)) {
            return false;
        }
        secondNode.neighbors.remove(first);
        edgeCount--;

        ComponentState formerComponent = firstNode.component;
        NavigableSet<TransportNodeId> firstSide = traverse(first, second, null);
        if (!firstSide.contains(second)) {
            NavigableSet<TransportNodeId> secondSide = new TreeSet<>(formerComponent.members);
            secondSide.removeAll(firstSide);
            split(formerComponent, firstSide, secondSide);
        }
        topologyRevision++;
        return true;
    }

    public boolean containsNode(TransportNodeId id) {
        return nodesById.containsKey(Objects.requireNonNull(id, "id"));
    }

    public int nodeCount() {
        return nodesById.size();
    }

    public int edgeCount() {
        return edgeCount;
    }

    public int componentCount() {
        return componentsById.size();
    }

    public long topologyRevision() {
        return topologyRevision;
    }

    public NavigableSet<TransportNodeId> nodes() {
        return immutableNodes(nodesById.keySet());
    }

    public NavigableSet<TransportEdge> edges() {
        TreeSet<TransportEdge> edges = new TreeSet<>();
        for (NodeState node : nodesById.values()) {
            for (TransportNodeId neighbor : node.neighbors) {
                if (node.id.compareTo(neighbor) < 0) {
                    edges.add(TransportEdge.between(node.id, neighbor));
                }
            }
        }
        return Collections.unmodifiableNavigableSet(edges);
    }

    public NavigableSet<TransportNodeId> neighbors(TransportNodeId id) {
        return immutableNodes(requireNode(id).neighbors);
    }

    public Optional<TransportComponent> componentOf(TransportNodeId id) {
        NodeState node = nodesById.get(Objects.requireNonNull(id, "id"));
        return node == null ? Optional.empty() : Optional.of(snapshot(node.component));
    }

    public List<TransportComponent> components() {
        List<TransportComponent> snapshots = new ArrayList<>(componentsById.size());
        for (ComponentState component : componentsById.values()) {
            snapshots.add(snapshot(component));
        }
        return List.copyOf(snapshots);
    }

    int lastMutationTraversalCount() {
        return lastMutationTraversalCount;
    }

    private void merge(ComponentState first, ComponentState second) {
        componentsById.remove(first.id());
        componentsById.remove(second.id());
        ComponentState retained = first.members.size() >= second.members.size() ? first : second;
        ComponentState absorbed = retained == first ? second : first;
        retained.members.addAll(absorbed.members);
        for (TransportNodeId id : absorbed.members) {
            nodesById.get(id).component = retained;
        }
        componentsById.put(retained.id(), retained);
    }

    private void split(
        ComponentState former,
        NavigableSet<TransportNodeId> first,
        NavigableSet<TransportNodeId> second
    ) {
        componentsById.remove(former.id());
        NavigableSet<TransportNodeId> retained = preferredRetainedPiece(first, second);
        NavigableSet<TransportNodeId> created = retained == first ? second : first;
        former.members.clear();
        former.members.addAll(retained);
        componentsById.put(former.id(), former);
        addComponent(created);
    }

    private void rebuildFormerComponent(
        ComponentState former,
        NavigableSet<TransportNodeId> remaining
    ) {
        NavigableSet<TransportNodeId> unvisited = new TreeSet<>(remaining);
        List<NavigableSet<TransportNodeId>> pieces = new ArrayList<>();
        while (!unvisited.isEmpty()) {
            TransportNodeId seed = unvisited.first();
            NavigableSet<TransportNodeId> piece = traverse(seed, null, unvisited);
            pieces.add(piece);
        }

        NavigableSet<TransportNodeId> retained = pieces.get(0);
        for (NavigableSet<TransportNodeId> piece : pieces) {
            if (piece.size() > retained.size()
                || (piece.size() == retained.size() && piece.first().compareTo(retained.first()) < 0)) {
                retained = piece;
            }
        }
        former.members.clear();
        former.members.addAll(retained);
        componentsById.put(former.id(), former);
        for (NavigableSet<TransportNodeId> piece : pieces) {
            if (piece != retained) {
                addComponent(piece);
            }
        }
    }

    private NavigableSet<TransportNodeId> traverse(
        TransportNodeId start,
        TransportNodeId stopWhenFound,
        NavigableSet<TransportNodeId> unvisited
    ) {
        TreeSet<TransportNodeId> visited = new TreeSet<>();
        ArrayDeque<TransportNodeId> queue = new ArrayDeque<>();
        visited.add(start);
        if (unvisited != null) {
            unvisited.remove(start);
        }
        queue.addLast(start);
        while (!queue.isEmpty()) {
            TransportNodeId current = queue.removeFirst();
            if (current.equals(stopWhenFound)) {
                break;
            }
            for (TransportNodeId neighbor : nodesById.get(current).neighbors) {
                if (visited.add(neighbor)) {
                    if (unvisited != null) {
                        unvisited.remove(neighbor);
                    }
                    queue.addLast(neighbor);
                }
            }
        }
        lastMutationTraversalCount += visited.size();
        return visited;
    }

    private void addComponent(NavigableSet<TransportNodeId> members) {
        ComponentState component = new ComponentState(new TreeSet<>(members));
        for (TransportNodeId id : members) {
            nodesById.get(id).component = component;
        }
        componentsById.put(component.id(), component);
    }

    private static NavigableSet<TransportNodeId> preferredRetainedPiece(
        NavigableSet<TransportNodeId> first,
        NavigableSet<TransportNodeId> second
    ) {
        if (first.size() != second.size()) {
            return first.size() > second.size() ? first : second;
        }
        return first.first().compareTo(second.first()) <= 0 ? first : second;
    }

    private NodeState requireNode(TransportNodeId id) {
        NodeState node = nodesById.get(Objects.requireNonNull(id, "id"));
        if (node == null) {
            throw new IllegalArgumentException("Unknown transport node: " + id);
        }
        return node;
    }

    private static void validateConnection(TransportNodeId first, TransportNodeId second) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        if (first.equals(second)) {
            throw new IllegalArgumentException("A transport node cannot connect to itself");
        }
        if (!first.dimensionId().equals(second.dimensionId())) {
            throw new IllegalArgumentException("A transport edge cannot cross dimensions");
        }
    }

    private static NavigableSet<TransportNodeId> immutableNodes(
        Iterable<TransportNodeId> ids
    ) {
        TreeSet<TransportNodeId> copy = new TreeSet<>();
        ids.forEach(copy::add);
        return Collections.unmodifiableNavigableSet(copy);
    }

    private static TransportComponent snapshot(ComponentState component) {
        return new TransportComponent(component.id(), component.members);
    }

    private static final class NodeState {
        private final TransportNodeId id;
        private final NavigableSet<TransportNodeId> neighbors = new TreeSet<>();
        private ComponentState component;

        private NodeState(TransportNodeId id) {
            this.id = id;
        }
    }

    private static final class ComponentState {
        private final NavigableSet<TransportNodeId> members;

        private ComponentState(NavigableSet<TransportNodeId> members) {
            this.members = members;
        }

        private TransportNodeId id() {
            return members.first();
        }
    }
}
