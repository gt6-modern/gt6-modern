// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * P12-E08 lifecycle: the pairing and relay registries are JVM-global like the
 * legacy static portal lists, so they are cleared on server start and stop
 * (legacy {@code MultiTileEntityMiniPortal.onServerStart/onServerStop} L209-210).
 * Everything is rebuildable at runtime; only the activation flag persists.
 */
@EventBusSubscriber(modid = "gt6modern")
public final class PortalLifecycleCleanup {

    private PortalLifecycleCleanup() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        resetPortalState();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        resetPortalState();
    }

    /** Shared reset body; package-private so the unit tests exercise the real path. */
    static void resetPortalState() {
        PortalChannels.resetAll();
        PortalRedstoneChannels.resetAll();
    }
}
