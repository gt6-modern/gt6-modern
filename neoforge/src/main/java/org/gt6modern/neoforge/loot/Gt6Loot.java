// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.gt6modern.core.Gt6ModernCore;

/** Registration point for the GT6 Modern global loot modifiers. */
public final class Gt6Loot {
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>>
        MODIFIERS = DeferredRegister.create(
            NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Gt6ModernCore.MOD_ID);

    static {
        MODIFIERS.register("small_ore_drop", () -> SmallOreDropModifier.CODEC);
        MODIFIERS.register("chest_injection", () -> Gt6ChestInjectionModifier.CODEC);
    }

    private Gt6Loot() {
    }

    public static void register(IEventBus modEventBus) {
        MODIFIERS.register(modEventBus);
    }
}
