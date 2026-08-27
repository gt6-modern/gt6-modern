// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/** Bounded, deterministic horizontal flood-scan plan used by the rotational pump. */
public final class RotationalPumpScanPlan {
    public static final int HORIZONTAL_RADIUS = 64;
    private final ArrayDeque<PumpPosition> toScan = new ArrayDeque<>();
    private final ArrayDeque<PumpPosition> toDrain = new ArrayDeque<>();
    private final Set<PumpPosition> checked = new HashSet<>();
    private PumpPosition origin;
    private int verticalDirection;

    public void begin(PumpPosition front, int verticalDirection) {
        if (verticalDirection != 1 && verticalDirection != -1) throw new IllegalArgumentException("vertical direction");
        origin = Objects.requireNonNull(front, "front");
        this.verticalDirection = verticalDirection;
        toScan.clear(); toDrain.clear(); checked.clear();
        checked.add(front); toScan.addLast(front); toDrain.addLast(front);
    }

    /**
     * Expands one complete breadth layer. The callback must return false for unloaded chunks, so no world load occurs.
     */
    public void scanNextLayer(Predicate<PumpPosition> matchingLoadedFluid) {
        Objects.requireNonNull(matchingLoadedFluid, "matchingLoadedFluid");
        int layerSize = toScan.size();
        for (int i = 0; i < layerSize; i++) {
            PumpPosition current = toScan.removeFirst();
            PumpPosition vertical = current.offset(0, verticalDirection, 0);
            // Legacy checks the vertical neighbour before horizontal expansion and immediately resets/returns.
            if (matchingLoadedFluid.test(vertical)) {
                begin(vertical, verticalDirection);
                return;
            }
            addIfMatching(current.offset(1, 0, 0), matchingLoadedFluid);
            addIfMatching(current.offset(-1, 0, 0), matchingLoadedFluid);
            addIfMatching(current.offset(0, 0, 1), matchingLoadedFluid);
            addIfMatching(current.offset(0, 0, -1), matchingLoadedFluid);
        }
    }

    public PumpPosition pollDrain() { return toDrain.pollLast(); }
    public boolean hasScanWork() { return !toScan.isEmpty(); }
    public boolean hasDrainWork() { return !toDrain.isEmpty(); }
    public int checkedCount() { return checked.size(); }
    public void clear() { toScan.clear(); toDrain.clear(); checked.clear(); origin = null; verticalDirection = 0; }

    private void addIfMatching(PumpPosition candidate, Predicate<PumpPosition> matchingLoadedFluid) {
        if (origin == null || Math.abs(candidate.x() - origin.x()) > HORIZONTAL_RADIUS
            || Math.abs(candidate.z() - origin.z()) > HORIZONTAL_RADIUS || !checked.add(candidate)) return;
        if (matchingLoadedFluid.test(candidate)) {
            toScan.addLast(candidate);
            toDrain.addLast(candidate);
        }
    }

    public record PumpPosition(int x, int y, int z) {
        public PumpPosition offset(int x, int y, int z) { return new PumpPosition(this.x + x, this.y + y, this.z + z); }
    }
}
