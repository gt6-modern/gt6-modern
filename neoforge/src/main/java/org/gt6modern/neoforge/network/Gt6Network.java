// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Modern NeoForge payload registration boundary. */
public final class Gt6Network {
    public static final String PROTOCOL_VERSION = "1";

    private Gt6Network() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Network::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToServer(
            ToggleSteamEnginePayload.TYPE,
            ToggleSteamEnginePayload.STREAM_CODEC,
            ToggleSteamEnginePayload::handle
        );
        event.registrar(PROTOCOL_VERSION).playToServer(
            ToggleSolarPanelPayload.TYPE,
            ToggleSolarPanelPayload.STREAM_CODEC,
            ToggleSolarPanelPayload::handle
        );
    }
}
