// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import java.util.List;

/**
 * Pure target-selection semantics of the legacy mini portal network.
 *
 * <p>Legacy anchor: {@code MultiTileEntityMiniPortal*#findTargetPortal} scans
 * the opposite-side list and keeps the candidate with the smallest squared
 * horizontal (XZ) distance, inside a 512 m margin of error. On an exact
 * distance tie the candidate closer in Y wins; the initial threshold doubles
 * as the comparison seed, so a candidate at exactly 512 m can still win when
 * no better target exists. Inactive candidates never pair.</p>
 */
public final class PortalLinkLogic {

    /** Legacy "Margin of Error to still work: 512 Meters". */
    public static final long LEGACY_RANGE_METERS = 512;
    public static final long LEGACY_MAX_RANGE_SQUARED = LEGACY_RANGE_METERS * LEGACY_RANGE_METERS;

    private PortalLinkLogic() {
    }

    /**
     * Selects the closest active candidate for a portal at the given position,
     * preserving the legacy scan order, tie-break and range seed exactly.
     * Returns {@code null} when no candidate qualifies.
     */
    public static PortalEndpoint selectTarget(
            List<PortalEndpoint> candidates, int x, int y, int z, long maxRangeSquared) {
        PortalEndpoint best = null;
        long bestDistance = maxRangeSquared;
        for (PortalEndpoint candidate : candidates) {
            if (!candidate.active()) continue;
            long distance = candidate.horizontalDistanceSquared(x, z);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            } else if (distance == bestDistance
                    && (best == null || Math.abs(candidate.y() - y) < Math.abs(best.y() - y))) {
                best = candidate;
            }
        }
        return best;
    }
}
