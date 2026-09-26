// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.gt6modern.core.machine.portal.PortalPairing;

/**
 * Server-global registry of portal pairing channels.
 *
 * <p>Legacy anchor: the per-class static lists
 * ({@code MultiTileEntityMiniPortalTwilight.sListWorldSide}, ...) are JVM-global
 * state; here every portal channel owns one {@link PortalPairing} instance and
 * the map is cleared on server stop (legacy {@code onServerStart/onServerStop}).</p>
 */
public final class PortalChannels {

    private static final Map<String, PortalPairing> CHANNELS = new ConcurrentHashMap<>();

    private PortalChannels() {
    }

    public static PortalPairing pairingFor(String channel) {
        return CHANNELS.computeIfAbsent(channel, c -> new PortalPairing(c));
    }

    /**
     * Non-creating lookup: the existing pairing for the channel, or {@code null}.
     * Teardown/unload paths must use this so unregistering after a server-stop
     * reset cannot resurrect an empty {@link PortalPairing} shell.
     */
    public static PortalPairing getExisting(String channel) {
        return CHANNELS.get(channel);
    }

    /** Legacy {@code onServerStart/onServerStop}: pairing state is rebuildable, never persisted. */
    public static void resetAll() {
        CHANNELS.clear();
    }
}
