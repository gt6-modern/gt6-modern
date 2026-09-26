// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalSide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * P12-E08 S3: portal runtime semantics on the real catalog rows — channel
 * derivation, diamond activation, persistence and pairing through the shared
 * channel registry.
 */
class PortalRuntimeTest {

    private static MachineCatalogEntry portalEntry(int legacyId) {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL).stream()
                .filter(entry -> entry.legacyId() == legacyId)
                .findFirst().orElseThrow();
    }

    private static PortalRuntime runtime(int legacyId) {
        return new PortalRuntime(portalEntry(legacyId), () -> { });
    }

    @AfterEach
    void resetChannels() {
        PortalChannels.resetAll();
    }

    @Test
    void channelDerivesFromTheLegacyClassName() {
        assertEquals("twilight", runtime(32001).channel(),
                "MultiTileEntityMiniPortalTwilight pairs on the twilight channel");
        assertEquals("deepdark", runtime(32003).channel());
    }

    @Test
    void activationRequiresADiamondAndIsIdempotent() {
        int[] changes = {0};
        PortalRuntime portal = new PortalRuntime(portalEntry(32001), () -> changes[0]++);

        assertFalse(portal.activateByPlayer(false), "legacy: nothing else activates the portal");
        assertFalse(portal.active());
        assertTrue(portal.activateByPlayer(true), "legacy: any diamond activates");
        assertTrue(portal.active());
        assertFalse(portal.activateByPlayer(true), "already active");
        assertTrue(changes[0] > 0, "activation must fire the changed event");
    }

    @Test
    void activationSurvivesSaveAndLoad() {
        PortalRuntime original = runtime(32001);
        original.activateByPlayer(true);
        CompoundTag saved = original.save();
        assertTrue(saved.getBoolean("active"));

        PortalRuntime restored = runtime(32001);
        restored.load(saved);
        assertTrue(restored.active());

        PortalRuntime fresh = runtime(32001);
        fresh.load(new CompoundTag());
        assertFalse(fresh.active(), "missing payload fails closed to inactive");
    }

    @Test
    void sideFollowsTheLegacyWorldDestinationSplit() {
        assertEquals(PortalSide.A, PortalRuntime.sideOf("minecraft:overworld"));
        assertEquals(PortalSide.B, PortalRuntime.sideOf("minecraft:the_nether"));
        assertEquals(PortalSide.B, PortalRuntime.sideOf("twilightforest:twilight_forest"));
    }

    @Test
    void pairedPortalsResolveEachOtherThroughTheSharedChannel() {
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(1, "twilight", PortalSide.A, "minecraft:overworld", 0, 64, 0, true));
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));

        var pairing = PortalChannels.pairingFor("twilight");
        assertEquals(2, pairing.targetOf(1).nodeId(), "world side pairs the twilight endpoint");
        assertEquals(1, pairing.targetOf(2).nodeId());
    }
}
