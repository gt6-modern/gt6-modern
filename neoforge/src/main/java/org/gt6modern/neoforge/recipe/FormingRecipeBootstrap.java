// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;

/** Publishes the immutable forming domain and the reviewed F04 vanilla machine domain through the shared consumer. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class FormingRecipeBootstrap {
    private FormingRecipeBootstrap() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UniversalProcessingRecipeManager.registerDomain("forming", FormingRuleCatalog::all);
            UniversalProcessingRecipeManager.registerDomain("f04_vanilla_fixed_machine",
                VanillaFixedMachineRuleDefinitions::all);
        });
    }
}

