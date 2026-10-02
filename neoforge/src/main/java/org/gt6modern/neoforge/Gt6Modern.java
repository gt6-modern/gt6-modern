// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.network.Gt6Network;
import org.gt6modern.neoforge.recipe.Gt6ProcessingRecipes;
import org.gt6modern.neoforge.registration.Gt6Registries;
import org.gt6modern.neoforge.transport.Gt6TransportNetworks;
import org.gt6modern.neoforge.worldgen.audit.Gt6WorldgenAudit;

/** NeoForge entry point for GT6 Modern platform integration. */
@Mod(Gt6ModernCore.MOD_ID)
public final class Gt6Modern {
    public Gt6Modern(IEventBus modEventBus, ModContainer modContainer) {
        Gt6Registries.register(modEventBus);
        org.gt6modern.neoforge.loot.Gt6Loot.register(modEventBus);
        Gt6Network.bootstrap(modEventBus);
        Gt6ProcessingRecipes.bootstrap();
        Gt6TransportNetworks.bootstrap();
        Gt6WorldgenAudit.bootstrap();
        org.gt6modern.neoforge.worldgen.CustomWorldgenReloadListener.bootstrap();
        org.gt6modern.neoforge.machine.ToolSiftingLastInteraction.bootstrap();
        org.gt6modern.neoforge.loot.Gt6ChestReplacement.bootstrap();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Gt6Client.bootstrap(modEventBus);
        }
    }
}
