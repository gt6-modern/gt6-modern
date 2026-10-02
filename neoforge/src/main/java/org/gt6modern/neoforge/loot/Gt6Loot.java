// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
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

    /**
     * Single source of truth for the modifier serializers. The DeferredRegister
     * consumes it at mod load; the issue-#324 decode guard replays exactly this
     * map so a JSON with an unregistered (or misspelled) {@code type} cannot
     * pass the unit gate while failing the real registry lookup on a server.
     */
    private static final Map<String, MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
        Map.of(
            "small_ore_drop", SmallOreDropModifier.CODEC,
            "chest_injection", Gt6ChestInjectionModifier.CODEC);

    static {
        SERIALIZERS.forEach((name, codec) -> MODIFIERS.register(name, () -> codec));
    }

    /** Registry-keyed snapshot of every registered modifier serializer. */
    public static Map<ResourceLocation, MapCodec<? extends IGlobalLootModifier>> serializers() {
        return SERIALIZERS.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
            entry -> ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, entry.getKey()),
            Map.Entry::getValue));
    }

    private Gt6Loot() {
    }

    public static void register(IEventBus modEventBus) {
        MODIFIERS.register(modEventBus);
    }
}
