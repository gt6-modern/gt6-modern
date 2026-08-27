// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Versioned semantic persistence payload for a rotational pump, excluding platform fluid storage. */
public record RotationalPumpSnapshot(
    int schemaVersion,
    RotationalPumpTier tier,
    long storedRu,
    boolean stopped,
    boolean active,
    long nextRescanTick
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public RotationalPumpSnapshot {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported rotational pump schema: " + schemaVersion);
        }
        if (tier == null || storedRu < 0 || storedRu > RotationalPumpState.maximumStoredRu(tier)
            || nextRescanTick < 0) {
            throw new IllegalArgumentException("Invalid rotational pump snapshot");
        }
    }
}
