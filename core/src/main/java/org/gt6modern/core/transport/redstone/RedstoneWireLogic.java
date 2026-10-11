// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.redstone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Pure-Java21 core for B04 catalog redstone world network propagation.
 *
 * <p>No Minecraft dependencies. Deterministic, self-contained solver for a
 * supplied physical graph snapshot. The caller owns the graph manager; this
 * class never mutates or caches persistent state across calls.</p>
 *
 * <p>Semantics are pinned to the legacy insulated redstone wire behaviour:
 * values are integers in [0, 15 * MAX_RANGE]; loss is subtracted per leg and
 * the maximum candidate wins. Cycles are finite and decay-free only in the
 * sense that final values are recomputed from seeds and never reused from a
 * previously emitted value, so removal of a seed clears a decay-free cycle in
 * a single solve.</p>
 */
public final class RedstoneWireLogic {

    /** Pinned value scale. Matches legacy {@code ITileEntityRedstoneWire.MAX_RANGE}. */
    public static final long MAX_RANGE = Integer.MAX_VALUE;

    public static final int FACES = 6;

    private RedstoneWireLogic() {
    }

    /**
     * Loss for a legacy registry id. Wires/cables of the dense metals lose
     * {@code MAX_RANGE/16}, signalum loses {@code MAX_RANGE/64}. Any other id is
     * invalid and throws.
     */
    public static long lossForLegacyId(int id) {
        return switch (id) {
            case 27000, 27006, 27500, 27506 -> MAX_RANGE / 16;
            case 27050, 27056 -> MAX_RANGE / 64;
            default -> throw new IllegalArgumentException("invalid legacy redstone wire id: " + id);
        };
    }

    /**
     * Immutable node snapshot.
     *
     * @param loss             per-leg loss, 1..MAX_RANGE
     * @param mode             mode baseline multiplier, 0..15
     * @param previousReceived previously received side, -1..5
     * @param vanillaLevels    external vanilla levels per face, each 0..15, length 6
     * @param neighbours       node index per face or -1, length 6
     */
    public record Node(long loss, int mode, int previousReceived,
                       int[] vanillaLevels, int[] neighbours) {

        public Node {
            if (loss < 1L || loss > MAX_RANGE) {
                throw new IllegalArgumentException("loss out of range: " + loss);
            }
            if (mode < 0 || mode > 15) {
                throw new IllegalArgumentException("mode out of range: " + mode);
            }
            if (previousReceived < -1 || previousReceived > 5) {
                throw new IllegalArgumentException("previousReceived out of range: " + previousReceived);
            }
            if (vanillaLevels == null || vanillaLevels.length != FACES) {
                throw new IllegalArgumentException("vanillaLevels must have length 6");
            }
            if (neighbours == null || neighbours.length != FACES) {
                throw new IllegalArgumentException("neighbours must have length 6");
            }
            for (int i = 0; i < FACES; i++) {
                int v = vanillaLevels[i];
                if (v < 0 || v > 15) {
                    throw new IllegalArgumentException("vanilla level out of range at " + i + ": " + v);
                }
            }
            vanillaLevels = Arrays.copyOf(vanillaLevels, FACES);
            neighbours = Arrays.copyOf(neighbours, FACES);
        }
    }

    /** Result per node: final value plus the received side, or -1 when undirected. */
    public record Result(long value, int receivedSide) {
    }

    /**
     * Solve the supplied physical connected graph. Only supplied edges are
     * traversed; isolated nodes are solved from their own seeds alone.
     *
     * <p>Algorithm: seed every node with the best local source, then propagate
     * with a bounded max-priority queue. A value is pushed only when it strictly
     * increases a node's value, so each edge relaxation is finite (values are
     * bounded by 15*MAX_RANGE) and the total work is
     * O((V+E) log V) for the supplied component snapshot. Stale queue entries
     * are skipped when their carried value is below the current node value.</p>
     */
    public static List<Result> solve(List<Node> nodes) {
        if (nodes == null) {
            throw new IllegalArgumentException("nodes must not be null");
        }
        int n = nodes.size();
        long[] values = new long[n];

        validateNeighbours(nodes, n);

        for (int i = 0; i < n; i++) {
            values[i] = seedValue(nodes.get(i));
        }

        PriorityQueue<long[]> queue = new PriorityQueue<>((a, b) -> Long.compare(b[1], a[1]));
        for (int i = 0; i < n; i++) {
            if (values[i] > 0L) {
                queue.add(new long[]{i, values[i]});
            }
        }

        while (!queue.isEmpty()) {
            long[] head = queue.poll();
            int src = (int) head[0];
            long srcValue = head[1];
            if (srcValue < values[src]) {
                continue;
            }
            Node node = nodes.get(src);
            int[] neighbours = node.neighbours();
            for (int face = 0; face < FACES; face++) {
                int dst = neighbours[face];
                if (dst < 0) {
                    continue;
                }
                long candidate = srcValue - node.loss();
                if (candidate <= 0L) {
                    continue;
                }
                if (candidate > values[dst]) {
                    values[dst] = candidate;
                    queue.add(new long[]{dst, candidate});
                }
            }
        }

        List<Result> results = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            results.add(new Result(values[i], receivedSide(nodes, values, i)));
        }
        return results;
    }

    private static void validateNeighbours(List<Node> nodes, int n) {
        for (int i = 0; i < n; i++) {
            int[] neighbours = nodes.get(i).neighbours();
            for (int face = 0; face < FACES; face++) {
                int dst = neighbours[face];
                if (dst < -1 || dst >= n) {
                    throw new IllegalArgumentException(
                            "neighbour index out of range at node " + i + " face " + face + ": " + dst);
                }
            }
        }
    }

    /**
     * Best local source for a node. The mode baseline competes against external
     * vanilla levels, except that a face which is a wire neighbour does not
     * contribute a vanilla seed (the wire face has no external vanilla source).
     */
    private static long seedValue(Node node) {
        long best = (long) node.mode() * MAX_RANGE - node.loss();
        for (int face = 0; face < FACES; face++) {
            if (node.neighbours()[face] >= 0) {
                continue;
            }
            long candidate = (long) node.vanillaLevels()[face] * MAX_RANGE - node.loss();
            if (candidate > best) {
                best = candidate;
            }
        }
        return Math.max(0L, best);
    }

    /**
     * Compute the received side from final values, after propagation.
     *
     * <p>The mode baseline competes. The previously received side is kept only
     * when strictly greater than the baseline; otherwise faces are scanned
     * 0..5, excluding the previous side, and updated only on a strict
     * improvement. Ties report -1.</p>
     */
    private static int receivedSide(List<Node> nodes, long[] values, int index) {
        Node node = nodes.get(index);
        long baseline = Math.max(0L, (long) node.mode() * MAX_RANGE - node.loss());
        int previous = node.previousReceived();

        int bestSide = -1;
        long best = baseline;

        if (previous >= 0 && previous < FACES) {
            long candidate = sideCandidate(nodes, values, index, previous);
            if (candidate > best) {
                best = candidate;
                bestSide = previous;
            }
        }

        for (int face = 0; face < FACES; face++) {
            if (face == previous) {
                continue;
            }
            long candidate = sideCandidate(nodes, values, index, face);
            if (candidate > best) {
                best = candidate;
                bestSide = face;
            }
        }

        return bestSide;
    }

    /**
     * Candidate received value for a face. For a wire neighbour the value is
     * the neighbour's final value minus the neighbouring source's loss; for an
     * external face the value is the external vanilla level minus this node's
     * loss.
     */
    private static long sideCandidate(List<Node> nodes, long[] values, int index, int face) {
        Node node = nodes.get(index);
        int neighbour = node.neighbours()[face];
        if (neighbour >= 0) {
            long neighbourValue = values[neighbour];
            long candidate = neighbourValue - nodes.get(neighbour).loss();
            return Math.max(0L, candidate);
        }
        return (long) node.vanillaLevels()[face] * MAX_RANGE - node.loss();
    }

    /** Clamped ceiling of raw signal over MAX_RANGE, in 0..15. */
    public static int visualSignal(long raw) {
        long normalized = raw <= 0L ? 0L : (raw + MAX_RANGE - 1L) / MAX_RANGE;
        return clamp15(normalized);
    }

    /** Clamped floor of raw signal over MAX_RANGE, in 0..15. */
    public static int comparatorSignal(long raw) {
        long normalized = raw <= 0L ? 0L : raw / MAX_RANGE;
        return clamp15(normalized);
    }

    /**
     * Output signal for a target face.
     *
     * @param raw           raw node value
     * @param received      received side, -1 when undirected
     * @param side          queried face
     * @param connected     whether the face is physically connected
     * @param targetIsWire  target is another redstone wire
     * @param targetDustOrSolid target is vanilla dust or a solid cube
     */
    public static int outputSignal(long raw, int received, int side, boolean connected,
                                   boolean targetIsWire, boolean targetDustOrSolid) {
        if (!connected || targetIsWire || received == side) {
            return 0;
        }
        int visual = visualSignal(raw);
        int deduction = targetDustOrSolid ? 1 : 0;
        return Math.max(0, visual - deduction);
    }

    /** Progress in 0..16000 scale (1000 * raw / MAX_RANGE). */
    public static long progress(long raw) {
        if (raw <= 0L) {
            return 0L;
        }
        return (1000L * raw) / MAX_RANGE;
    }

    private static int clamp15(long value) {
        if (value <= 0L) {
            return 0;
        }
        if (value >= 15L) {
            return 15;
        }
        return (int) value;
    }
}
