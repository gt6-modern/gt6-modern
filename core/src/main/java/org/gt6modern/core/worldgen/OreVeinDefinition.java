// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;

/** Immutable gameplay and placement semantics for one GT6-style large vein. */
public record OreVeinDefinition(
    OreVeinId id,
    boolean enabledByDefault,
    OreVeinHeightRange heightRange,
    int selectionWeight,
    int density,
    int horizontalSizeBlocks,
    int minimumDistanceFromSpawnBlocks,
    boolean indicatorRocks,
    OreVeinMaterials materials,
    WorldgenPlacementScope placementScope
) implements Comparable<OreVeinDefinition> {
    public OreVeinDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(heightRange, "heightRange");
        Objects.requireNonNull(materials, "materials");
        Objects.requireNonNull(placementScope, "placementScope");
        if (selectionWeight <= 0) {
            throw new IllegalArgumentException("Ore-vein selection weight must be positive");
        }
        if (density <= 0) {
            throw new IllegalArgumentException("Ore-vein density must be positive");
        }
        if (horizontalSizeBlocks <= 0) {
            throw new IllegalArgumentException("Ore-vein horizontal size must be positive");
        }
        if (minimumDistanceFromSpawnBlocks < 0) {
            throw new IllegalArgumentException(
                "Ore-vein minimum distance from spawn must not be negative"
            );
        }
    }

    @Override
    public int compareTo(OreVeinDefinition other) {
        return id.compareTo(other.id);
    }
}
