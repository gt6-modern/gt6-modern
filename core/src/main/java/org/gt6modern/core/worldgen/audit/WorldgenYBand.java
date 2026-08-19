// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

/** Signed, fixed-width half-open vertical band used by distribution reports. */
public record WorldgenYBand(int minimumY, int maximumYExclusive)
        implements Comparable<WorldgenYBand> {
    public WorldgenYBand {
        if (minimumY >= maximumYExclusive) {
            throw new IllegalArgumentException("Worldgen Y band must not be empty");
        }
    }

    public static WorldgenYBand containing(int y, int width) {
        if (width <= 0) {
            throw new IllegalArgumentException("Worldgen Y-band width must be positive");
        }
        int minimum = Math.multiplyExact(Math.floorDiv(y, width), width);
        return new WorldgenYBand(minimum, Math.addExact(minimum, width));
    }

    @Override
    public int compareTo(WorldgenYBand other) {
        int minimumOrder = Integer.compare(minimumY, other.minimumY);
        return minimumOrder != 0
            ? minimumOrder
            : Integer.compare(maximumYExclusive, other.maximumYExclusive);
    }
}
