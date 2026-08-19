// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/**
 * Signed vertical bounds for the legacy large-vein base and its highest layer.
 *
 * <p>The minimum is the inclusive lower bound for the selected base Y, not the
 * lowest generated block: bottom and spread material may reach one block below
 * it. The maximum is exclusive for every generated layer. Six levels between
 * the two configured bounds are required because the highest layer uses base
 * Y + 5.</p>
 */
public record OreVeinHeightRange(
    int minimumBaseYInclusive,
    int maximumLayerYExclusive
) {
    private static final int LEGACY_LAYER_SPAN = 6;

    public OreVeinHeightRange {
        long span = (long) maximumLayerYExclusive - minimumBaseYInclusive;
        if (span < LEGACY_LAYER_SPAN) {
            throw new IllegalArgumentException(
                "Ore-vein height range must contain at least six levels"
            );
        }
        if (minimumBaseYInclusive == Integer.MIN_VALUE) {
            throw new IllegalArgumentException(
                "Ore-vein minimum base Y must leave room for the lower layer"
            );
        }
    }

    /** Exclusive upper bound for a base Y whose top layer remains in range. */
    public int baseYUpperBoundExclusive() {
        return maximumLayerYExclusive - (LEGACY_LAYER_SPAN - 1);
    }

    public int minimumGeneratedYInclusive() {
        return minimumBaseYInclusive - 1;
    }

    public boolean containsGeneratedLayerY(int y) {
        return y >= minimumGeneratedYInclusive() && y < maximumLayerYExclusive;
    }
}
