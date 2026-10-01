// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.core.Position;
import net.minecraft.core.dispensing.ProjectileDispenseBehavior;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterDispenseItemBehaviorEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.item.Gt6ArrowItems;

/**
 * Dispenser launch for GT arrows: legacy {@code Behavior_Arrow.onDispense}
 * launches with {@code speed * 1.10} and precision 6.0 — the vanilla
 * {@code ProjectileDispenseBehavior} defaults match both, so only the
 * projectile factory needs overriding. Dispensed arrows are pickup-allowed
 * (legacy {@code canBePickedUp = 1}).
 */
@EventBusSubscriber(modid = Gt6ModernCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class Gt6ArrowDispenseBootstrap {
    @SubscribeEvent
    public static void registerDispenseBehaviors(RegisterDispenseItemBehaviorEvent event) {
        for (var entry : Gt6ArrowItems.ALL.values()) {
            Gt6ArrowItem item = entry.get();
            event.register(item, new ProjectileDispenseBehavior() {
                @Override
                protected Projectile getProjectile(Level level, Position position, ItemStack stack) {
                    MaterialArrowEntity arrow = item.isPotionArrow()
                        ? new PotionArrowEntity(level, position.x(), position.y(), position.z())
                        : new MaterialArrowEntity(level, position.x(), position.y(), position.z());
                    arrow.setArrowStack(stack);
                    arrow.pickup = AbstractArrow.Pickup.ALLOWED;
                    return arrow;
                }
            });
        }
    }

    private Gt6ArrowDispenseBootstrap() {}
}
