// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Central registration point for GT6 Modern data providers. */
public final class Gt6DataGenerators {
    private Gt6DataGenerators() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6DataGenerators::gatherData);
    }

    private static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterItemTagsProvider(
                event.getGenerator().getPackOutput(),
                event.getLookupProvider(),
                event.getExistingFileHelper()
            )
        );
    }
}
