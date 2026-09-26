// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Platform helper for the legacy {@code DamageSourceBumble} (pinned legacy
 * {@code 3703e403}): the {@code gt6modern:bumble} damage type bypasses armor and
 * reports the legacy death message. Pure attack math lives in
 * {@code org.gt6modern.core.bee.BumbleCombat}.
 */
public final class BumbleDamage {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(
        Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("gt6modern", "bumble"));

    private BumbleDamage() {
    }

    /** Resolves the registered damage type holder from the level's registry access. */
    public static Holder.Reference<DamageType> holder(Level level) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE);
    }

    /** Creates the armor-bypassing bumble-sting source with the localized death message. */
    public static DamageSource source(Level level) {
        Holder.Reference<DamageType> type = holder(level);
        return new DamageSource(type) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatable("death.attack.gt6modern.bumble",
                    victim.getName().copy().withStyle(ChatFormatting.RED))
                    .withStyle(ChatFormatting.WHITE);
            }
        };
    }
}
