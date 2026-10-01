// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.entity.Gt6ArrowSpecs;
import org.gt6modern.neoforge.item.Gt6ArrowItem;

/**
 * Modern port of {@code Behavior_Arrow.onLeftClickEntity}: poking a creature
 * with an arrow item in hand applies the arrow's Fire Aspect and consumes one
 * arrow outside creative. (The legacy BullshitA/B full-melee-enchantment
 * simulation is a recorded deviation.)
 */
@EventBusSubscriber(modid = Gt6ModernCore.MOD_ID)
public final class Gt6ArrowMeleeHandler {
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof Gt6ArrowItem)) return;

        int fireAspect = 0;
        var access = player.level().registryAccess();
        var holder = access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .listElements()
            .filter(h -> h.key().location().getPath().equals("fire_aspect"))
            .findFirst()
            .orElse(null);
        if (holder != null) {
            fireAspect = stack.getEnchantmentLevel(holder.value());
        }
        if (fireAspect > 0) {
            target.igniteForTicks(Gt6ArrowSpecs.fireDamage(target.isOnFire(), fireAspect));
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        // no damage override: legacy returns false and lets the vanilla punch
        // proceed; the enchantment fire and the arrow consumption are the GT
        // additions.
    }

    private Gt6ArrowMeleeHandler() {}
}
