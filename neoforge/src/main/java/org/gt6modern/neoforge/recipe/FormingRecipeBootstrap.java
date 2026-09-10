// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;

/** Publishes the immutable forming domain through the shared processing consumer. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class FormingRecipeBootstrap {
    private FormingRecipeBootstrap() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> UniversalProcessingRecipeManager.registerDomain("forming", FormingRuleCatalog::all));
    }
}

