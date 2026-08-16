// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.gt6modern.core.Gt6ModernCore;

/**
 * Minimal NeoForge entry point. Gameplay registration begins in later tasks.
 */
@Mod(Gt6ModernCore.MOD_ID)
public final class Gt6Modern {
    public Gt6Modern(IEventBus modEventBus, ModContainer modContainer) {
        // T000 intentionally registers no gameplay content.
    }
}
