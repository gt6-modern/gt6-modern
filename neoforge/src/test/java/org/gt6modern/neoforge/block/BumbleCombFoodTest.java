// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.junit.jupiter.api.Test;

/** Locks the five edible comb items (legacy MultiItemFood.java:226-239) on the real items. */
class BumbleCombFoodTest {

    private static boolean edible(BumbleComb comb) {
        return switch (comb.id()) {
            case "honey", "water", "jungle", "shroom", "royal" -> true;
            default -> false;
        };
    }

    @Test
    void edibleCombsCarryTheSourceFoodComponent() {
        for (BumbleComb comb : BumbleComb.ALL) {
            if (!edible(comb)) continue;
            ItemStack stack = new ItemStack(Gt6BumbleCombs.item(comb));
            FoodProperties food = stack.get(DataComponents.FOOD);
            assertNotNull(food, comb.id());
            assertEquals(1, food.nutrition(), comb.id());
            assertEquals(0.2F, food.saturation(), 0.0001F, comb.id());
            assertFalse(food.canAlwaysEat(), comb.id());
            assertEquals(16, stack.getItem().getUseDuration(stack, null), comb.id());
        }
    }

    @Test
    void everyOtherCombStaysAPlainItem() {
        for (BumbleComb comb : BumbleComb.ALL) {
            if (edible(comb)) continue;
            ItemStack stack = new ItemStack(Gt6BumbleCombs.item(comb));
            assertNull(stack.get(DataComponents.FOOD), comb.id());
            assertTrue(!stack.isEmpty(), comb.id());
        }
    }
}
