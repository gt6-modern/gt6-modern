// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Focused tests for the pairing registry, mirroring the legacy static list
 * bookkeeping of {@code MultiTileEntityMiniPortal}.
 */
class PortalPairingTest {

    private static PortalEndpoint node(long id, PortalSide side, String dimension, int x, int z, boolean active) {
        return new PortalEndpoint(id, "twilight", side, dimension, x, 64, z, active);
    }

    @Test
    void oppositeSidesPairAndBothSeeEachOther() {
        PortalPairing pairing = new PortalPairing("twilight");
        PortalEndpoint a = node(1, PortalSide.A, "minecraft:overworld", 0, 0, true);
        PortalEndpoint b = node(2, PortalSide.B, "twilightforest", 30, 0, true);

        pairing.register(a);
        pairing.register(b);

        assertEquals(b, pairing.targetOf(1));
        assertEquals(a, pairing.targetOf(2));
    }

    @Test
    void sameSideNeverPairs() {
        PortalPairing pairing = new PortalPairing("twilight");
        PortalEndpoint a1 = node(1, PortalSide.A, "minecraft:overworld", 0, 0, true);
        PortalEndpoint a2 = node(2, PortalSide.A, "minecraft:overworld", 5, 0, true);
        pairing.register(a1);
        pairing.register(a2);

        assertNull(pairing.targetOf(1));
        assertNull(pairing.targetOf(2));
    }

    @Test
    void activationOfOneSideReLinksTheOther() {
        PortalPairing pairing = new PortalPairing("twilight");
        PortalEndpoint a = node(1, PortalSide.A, "minecraft:overworld", 0, 0, true);
        PortalEndpoint b = node(2, PortalSide.B, "twilightforest", 30, 0, false);
        pairing.register(a);
        pairing.register(b);
        assertNull(pairing.targetOf(1), "inactive portals never pair");

        pairing.register(new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest", 30, 64, 0, true));

        assertEquals(new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest", 30, 64, 0, true),
                pairing.targetOf(1), "activating the destination re-links the world side");
    }

    @Test
    void unregisteringATargetReLinksDependents() {
        PortalPairing pairing = new PortalPairing("twilight");
        pairing.register(node(1, PortalSide.A, "minecraft:overworld", 0, 0, true));
        pairing.register(node(2, PortalSide.B, "twilightforest", 30, 0, true));
        pairing.register(node(3, PortalSide.B, "twilightforest", 200, 0, true));
        assertEquals(2, pairing.targetOf(1).nodeId());

        pairing.unregister(2);

        assertEquals(3, pairing.targetOf(1).nodeId(),
                "legacy removeThisPortalFromLists: dependents re-find their closest target");
    }

    @Test
    void unregisteringTheLastOppositePortalClearsTheLink() {
        PortalPairing pairing = new PortalPairing("twilight");
        pairing.register(node(1, PortalSide.A, "minecraft:overworld", 0, 0, true));
        pairing.register(node(2, PortalSide.B, "twilightforest", 30, 0, true));
        pairing.unregister(2);

        assertNull(pairing.targetOf(1));
    }

    @Test
    void linkChangesFireTheChangeListener() {
        int[] changes = {0};
        PortalPairing pairing = new PortalPairing("twilight", id -> changes[0]++);
        pairing.register(node(1, PortalSide.A, "minecraft:overworld", 0, 0, true));
        int afterFirst = changes[0];
        pairing.register(node(2, PortalSide.B, "twilightforest", 30, 0, true));

        assertEquals(2, changes[0] - afterFirst, "forming a link fires once per linked endpoint (both sides)");
    }
}
