// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Loaded item/fluid long-distance topology, independent of platform inventories and tanks.
 * The world adapter owns one instance per medium per level and removes nodes on break/unload.
 * Derived routes and sender claims are transient; only endpoint facing/stopped state
 * belongs in world persistence. Calls are confined to the authoritative server thread.
 *
 * <p>Semantics follow pinned GT6 3703e403 item and fluid long-distance endpoints:
 * source-back entry, target-front connection, target-back output, one sender per
 * target and stopped-source gating. Media and registered segment variants never mix.</p>
 */
public final class LongDistancePipelineNetwork {
    private final Map<Position, Segment> segments = new HashMap<>();
    private final Map<Position, Endpoint> endpoints = new HashMap<>();
    private final Map<Position, Scan> scans = new HashMap<>();
    private final Map<Position, Position> senders = new HashMap<>();

    public void putSegment(Position position, Segment segment) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(segment, "segment");
        if (segment.equals(segments.get(position))) return;
        endpoints.remove(position);
        segments.put(position, segment);
        invalidate(position);
    }

    public void putEndpoint(Position position, Medium medium, Direction facing, boolean stopped) {
        Objects.requireNonNull(position, "position");
        var replacement = new Endpoint(Objects.requireNonNull(medium, "medium"),
            Objects.requireNonNull(facing, "facing"), stopped);
        Endpoint previous = endpoints.put(position, replacement);
        segments.remove(position);
        // Legacy setStateOnOff does not release the sender's target claim.
        if (previous == null || previous.medium() != medium || previous.facing() != facing) invalidate(position);
    }

    /** Removes a broken or unloaded node; restoring it triggers lazy rediscovery. */
    public void remove(Position position) {
        Objects.requireNonNull(position, "position");
        boolean existed = segments.remove(position) != null;
        existed |= endpoints.remove(position) != null;
        if (existed) invalidate(position);
    }

    /** Resolves and claims the target, including for a simulated insertion or inventory/tank query. */
    public Optional<Route> route(Position source) {
        Objects.requireNonNull(source, "source");
        Endpoint endpoint = endpoints.get(source);
        if (endpoint == null || endpoint.stopped()) return Optional.empty();
        // Legacy scanPipes blocks a receiver's new scan, but checkTarget reuses its existing route.
        if (senders.containsKey(source) && !scans.containsKey(source)) return Optional.empty();
        Scan scan = scans.computeIfAbsent(source, position -> scan(position, endpoint));
        if (scan.route().isEmpty()) return Optional.empty();
        Route route = scan.route().get();
        Position owner = senders.putIfAbsent(route.target(), source);
        return owner == null || owner.equals(source) ? scan.route() : Optional.empty();
    }

    /** Explicit tool scan; does not claim the candidate or change stopped state. */
    public void rescan(Position source) {
        Objects.requireNonNull(source, "source");
        Endpoint endpoint = endpoints.get(source);
        if (endpoint == null || sender(source).isPresent()) return;
        scans.put(source, scan(source, endpoint));
    }

    /** The sender whose cached candidate still points at this receiver. */
    public Optional<Position> sender(Position receiver) {
        Objects.requireNonNull(receiver, "receiver");
        Position source = senders.get(receiver);
        if (source == null || !endpoints.containsKey(source)) return Optional.empty();
        Scan cached = scans.get(source);
        return cached != null && cached.route().filter(route -> route.target().equals(receiver)).isPresent()
            ? Optional.of(source) : Optional.empty();
    }

    /** Unscanned is empty; an unsuccessful scan hints at the source itself. */
    public Optional<Position> targetHint(Position source) {
        Objects.requireNonNull(source, "source");
        Scan cached = scans.get(source);
        return cached == null ? Optional.empty() : Optional.of(cached.route().map(Route::target).orElse(source));
    }

    private Scan scan(Position source, Endpoint endpoint) {
        Set<Position> observed = new HashSet<>();
        observed.add(source);
        Position start = source.offset(endpoint.facing().opposite());
        observed.add(start);
        Segment material = segments.get(start);
        if (material == null || material.medium() != endpoint.medium()
            || material.medium() == Medium.FLUID && material.maximumTemperatureK() <= 0) {
            return new Scan(Optional.empty(), observed);
        }

        var pending = new ArrayDeque<Position>();
        Set<Position> visited = new HashSet<>();
        pending.add(start);
        visited.add(start);
        while (!pending.isEmpty()) {
            Position current = pending.removeFirst();
            for (Direction side : Direction.values()) {
                Position adjacent = current.offset(side);
                observed.add(adjacent);
                if (adjacent.equals(source)) continue;
                Segment next = segments.get(adjacent);
                if (material.equals(next)) {
                    if (visited.add(adjacent)) pending.addLast(adjacent);
                    continue;
                }
                Endpoint target = endpoints.get(adjacent);
                if (target != null && target.medium() == endpoint.medium()
                    && adjacent.offset(target.facing()).equals(current)) {
                    var route = new Route(adjacent, adjacent.offset(target.facing().opposite()),
                        target.facing(), material.maximumTemperatureK());
                    return new Scan(Optional.of(route), observed);
                }
            }
        }
        return new Scan(Optional.empty(), observed);
    }

    private void invalidate(Position changed) {
        var iterator = scans.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (!entry.getValue().observed().contains(changed)) continue;
            entry.getValue().route().ifPresent(route -> senders.remove(route.target(), entry.getKey()));
            iterator.remove();
        }
    }

    private record Endpoint(Medium medium, Direction facing, boolean stopped) {}
    private record Scan(Optional<Route> route, Set<Position> observed) {}

    public record Position(int x, int y, int z) {
        public Position offset(Direction direction) {
            return new Position(x + direction.dx, y + direction.dy, z + direction.dz);
        }
    }

    /** materialKey identifies the exact registered pipe variant, not merely its temperature. */
    public record Segment(Medium medium, String materialKey, long maximumTemperatureK) {
        public Segment {
            Objects.requireNonNull(medium, "medium");
            Objects.requireNonNull(materialKey, "materialKey");
        }
    }
    public enum Medium { ITEM, FLUID }
    public record Route(Position target, Position outputPosition, Direction outputSide,
                        long maximumTemperatureK) {}

    public enum Direction {
        DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1),
        WEST(-1, 0, 0), EAST(1, 0, 0);

        private final int dx;
        private final int dy;
        private final int dz;

        Direction(int dx, int dy, int dz) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }

        public Direction opposite() {
            return switch (this) {
                case DOWN -> UP;
                case UP -> DOWN;
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }
    }
}
