// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Focused tests for the legacy {@code findTargetPortal} scan semantics. */
class PortalLinkLogicTest {

    private static PortalEndpoint node(long id, PortalSide side, int x, int y, int z, boolean active) {
        return new PortalEndpoint(id, "test", side, "overworld", x, y, z, active);
    }

    @Test
    void picksTheClosestCandidateByHorizontalDistance() {
        PortalEndpoint far = node(2, PortalSide.B, 100, 64, 0, true);
        PortalEndpoint near = node(3, PortalSide.B, 10, 64, 0, true);

        PortalEndpoint target = PortalLinkLogic.selectTarget(
                List.of(far, near), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED);

        assertEquals(near, target);
    }

    @Test
    void candidatesBeyondTheLegacyMarginNeverWin() {
        PortalEndpoint atLimit = node(2, PortalSide.B, 512, 64, 0, true);
        PortalEndpoint beyond = node(3, PortalSide.B, 513, 64, 0, true);

        assertEquals(atLimit, PortalLinkLogic.selectTarget(
                List.of(beyond, atLimit), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED),
                "legacy keeps a portal at exactly the 512 m margin via the tie seed");
        assertNull(PortalLinkLogic.selectTarget(
                List.of(beyond), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED),
                "anything strictly beyond the margin is out of range");
    }

    @Test
    void horizontalTieBreaksOnTheSmallerYDifference() {
        PortalEndpoint higher = node(2, PortalSide.B, 40, 90, 0, true);
        PortalEndpoint closer = node(3, PortalSide.B, 40, 65, 0, true);

        PortalEndpoint target = PortalLinkLogic.selectTarget(
                List.of(higher, closer), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED);

        assertEquals(closer, target);
    }

    @Test
    void inactiveCandidatesNeverPair() {
        PortalEndpoint inactive = node(2, PortalSide.B, 1, 64, 0, false);
        PortalEndpoint active = node(3, PortalSide.B, 400, 64, 0, true);

        assertEquals(active, PortalLinkLogic.selectTarget(
                List.of(inactive, active), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED));
        assertNull(PortalLinkLogic.selectTarget(
                List.of(inactive), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED));
    }

    @Test
    void noCandidatesYieldsNoTarget() {
        assertNull(PortalLinkLogic.selectTarget(
                List.of(), 0, 64, 0, PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED));
    }
}
