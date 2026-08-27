// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Modern NeoForge payload registration boundary. */
public final class Gt6Network {
    public static final String PROTOCOL_VERSION = "1";
    private static final List<ServerPayloadRegistration> PLAY_TO_SERVER = List.of(
        new ServerPayloadRegistration(ToggleSteamEnginePayload.TYPE, event -> event.registrar(PROTOCOL_VERSION).playToServer(
            ToggleSteamEnginePayload.TYPE, ToggleSteamEnginePayload.STREAM_CODEC, ToggleSteamEnginePayload::handle
        )),
        new ServerPayloadRegistration(ToggleSolarPanelPayload.TYPE, event -> event.registrar(PROTOCOL_VERSION).playToServer(
            ToggleSolarPanelPayload.TYPE, ToggleSolarPanelPayload.STREAM_CODEC, ToggleSolarPanelPayload::handle
        ))
    );

    private Gt6Network() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Network::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PLAY_TO_SERVER.forEach(registration -> registration.register(event));
    }

    /** Exact production registrations, exposed package-wide for a mutation-sensitive seam test. */
    static List<CustomPacketPayload.Type<?>> registeredPlayToServerPayloadTypes() {
        return PLAY_TO_SERVER.stream().map(ServerPayloadRegistration::type).toList();
    }

    private record ServerPayloadRegistration(
        CustomPacketPayload.Type<?> type,
        Consumer<RegisterPayloadHandlersEvent> action
    ) {
        private void register(RegisterPayloadHandlersEvent event) {
            action.accept(event);
        }
    }
}
