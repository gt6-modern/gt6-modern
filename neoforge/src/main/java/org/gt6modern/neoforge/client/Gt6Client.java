// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Physical-client-only registrations kept out of common initialization. */
public final class Gt6Client {
    private Gt6Client() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        TreePlantColors.bootstrap(modEventBus);
        modEventBus.addListener(Gt6Client::registerScreens);
        modEventBus.addListener(Gt6Client::registerBlockEntityRenderers);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Gt6Menus.KINETIC_CRUSHER.get(), CrusherScreen::new);
    }

    private static void registerBlockEntityRenderers(
        EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(),
            BronzeSteamEngineDynamicRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRONZE_FLUID_PIPE.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRASS_ITEM_PIPE.get(),
            SideAttachmentRenderer::new
        );
    }
}
