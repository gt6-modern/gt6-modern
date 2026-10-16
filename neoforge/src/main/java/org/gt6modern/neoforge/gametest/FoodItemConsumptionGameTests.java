// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodItemConsumptionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void naturallyAcquiredBerriesAndTreeFoodsHaveExactEdibility(GameTestHelper helper) {
        for (int id : new int[] {110, 130, 140, 150, 160, 170, 180, 190, 260, 280, 290}) {
            var food = stack(id, 1).get(DataComponents.FOOD);
            require(food != null, "Natural food has no FOOD component: " + id);
            require(food.nutrition() == (id < 200 ? 1 : 2), "Wrong source nutrition: " + id);
            require(Math.abs(food.saturation() - 1.2F) < 0.0001F, "Wrong source saturation: " + id);
            require(!food.canAlwaysEat(), "Source food incorrectly always edible: " + id);
        }
        require(stack(12050, 1).get(DataComponents.FOOD) == null, "Rubber resin is not edible");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void completedMealsApplyTrackerOnceButAbortedAndFullMealsDoNot(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        var berries = stack(110, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, berries);
        require(berries.get(DataComponents.FOOD) != null, "Blueberry is not consumable");
        require(berries.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Hungry player could not begin eating");
        player.stopUsingItem();
        require(berries.getCount() == 2 && PlayerFoodTracker.snapshot(player).sugar() == 0,
            "Interrupted meal consumed food or changed tracker");
        var result = berries.getItem().finishUsingItem(berries, helper.getLevel(), player);
        require(result.getCount() == 1 && player.getFoodData().getFoodLevel() == 11,
            "Completed survival meal did not consume one item and restore source nutrition");
        require(PlayerFoodTracker.snapshot(player).sugar() == 8, "Meal tracker not applied exactly once");
        player.getFoodData().setFoodLevel(20);
        player.setItemInHand(InteractionHand.MAIN_HAND, result);
        require(!result.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Full survival player could eat non-always-edible food");
        require(PlayerFoodTracker.snapshot(player).sugar() == 8, "Rejected meal changed tracker");

        var creative = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        creative.setGameMode(GameType.CREATIVE);
        require(creative.getAbilities().instabuild, "Creative fixture did not enable creative abilities");
        creative.getFoodData().setFoodLevel(10);
        var creativeBerries = stack(110, 2);
        var creativeResult = creativeBerries.getItem().finishUsingItem(creativeBerries, helper.getLevel(), creative);
        require(creativeResult.getCount() == 2, "Creative meal consumed an item");
        require(PlayerFoodTracker.snapshot(creative).sugar() == 8,
            "Creative successful consumption did not preserve source tracker effect");
        helper.succeed();
    }

    private static ItemStack stack(int metadata, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_food_" + metadata)), count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
