// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.core.dispenser.ProjectileDispenseBehavior;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterDispenseItemBehaviorEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.item.Gt6ArrowItems;

/**
 * Dispenser launch for GT arrows: legacy {@code Behavior_Arrow.onDispense}
 * launches with {@code speed * 1.10} and precision 6.0 — the vanilla
 * {@code ProjectileDispenseBehavior} defaults (power 1.1, uncertainty 6.0)
 * match both, so the stock behavior with the GT arrow as its ProjectileItem
 * is a 1:1 port. Dispensed arrows are pickup-allowed (legacy
 * {@code canBePickedUp = 1}).
 */
@EventBusSubscriber(modid = Gt6ModernCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class Gt6ArrowDispenseBootstrap {
    @SubscribeEvent
    public static void registerDispenseBehaviors(RegisterDispenseItemBehaviorEvent event) {
        for (var entry : Gt6ArrowItems.ALL.values()) {
            event.register(entry.get(), new ProjectileDispenseBehavior(entry.get()));
        }
    }

    private Gt6ArrowDispenseBootstrap() {}
}
