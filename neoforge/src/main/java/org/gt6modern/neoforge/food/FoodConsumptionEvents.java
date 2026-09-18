// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.food;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.gt6modern.core.food.FoodSourceTrackerLookup;
import org.gt6modern.neoforge.item.CatalogFoodItem;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Applies source FoodStat counters to completed consumption by non-catalog items. */
@EventBusSubscriber(modid = "gt6modern")
public final class FoodConsumptionEvents {
    private FoodConsumptionEvents() {}

    @SubscribeEvent
    public static void afterUseFinished(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || event.getItem().getItem() instanceof CatalogFoodItem) return;
        new ItemStackRecipeAdapter().toRecipeInput(event.getItem(), player.registryAccess())
            .flatMap(FoodSourceTrackerLookup::find)
            .ifPresent(delta -> PlayerFoodTracker.change(player, delta));
    }
}
