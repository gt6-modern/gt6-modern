// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.recipe.Gt6ProcessingRecipes;
import org.gt6modern.neoforge.registration.Gt6Registries;

/** NeoForge entry point for GT6 Modern platform integration. */
@Mod(Gt6ModernCore.MOD_ID)
public final class Gt6Modern {
    public Gt6Modern(IEventBus modEventBus, ModContainer modContainer) {
        Gt6Registries.register(modEventBus);
        Gt6ProcessingRecipes.bootstrap();
    }
}
