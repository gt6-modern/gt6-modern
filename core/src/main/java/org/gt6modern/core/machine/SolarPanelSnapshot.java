// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Persistent semantic state of one legacy electric solar panel. */
public record SolarPanelSnapshot(
    int schemaVersion,
    long outputPerTick,
    long storedEnergy,
    boolean stopped,
    boolean active,
    boolean emittedEnergy,
    boolean skyKnown,
    boolean skyVisible
) {
    public SolarPanelSnapshot {
        if (schemaVersion != 1) throw new IllegalArgumentException("unsupported solar schema");
        if (outputPerTick <= 0 || storedEnergy < 0 || storedEnergy > outputPerTick) {
            throw new IllegalArgumentException("invalid solar panel energy state");
        }
    }

    public long minimumOutput() {
        return outputPerTick / 8;
    }
}
