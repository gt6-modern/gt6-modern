// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Physical-client-only registrations kept out of common initialization. */
public final class Gt6Client {
    private Gt6Client() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Client::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Gt6Menus.KINETIC_CRUSHER.get(), CrusherScreen::new);
    }
}
