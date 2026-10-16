// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodExtendedConsumptionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void actualFruitCanRestoresNutritionAndReturnsItsRealEmptyCan(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        var food = stack("standalone_multi_item_cans_32", 1);
        require(food.get(DataComponents.FOOD) != null, "Actual fruit can is not edible");
        var result = food.getItem().finishUsingItem(food, helper.getLevel(), player);
        require(result.is(stack("standalone_multi_item_random_tools_998", 1).getItem()) && result.getCount() == 1,
            "Consumed can did not return exactly one real empty can");
        require(player.getFoodData().getFoodLevel() == 14, "Fruit can source nutrition4 not restored");
        require(PlayerFoodTracker.snapshot(player).sugar() == 20, "Fruit can source sugar20 not applied once");
        var creative = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        creative.setGameMode(GameType.CREATIVE);
        require(creative.getAbilities().instabuild, "Creative fixture did not enable creative abilities");
        creative.getFoodData().setFoodLevel(10);
        var creativeCan = stack("standalone_multi_item_cans_32", 1);
        var retained = creativeCan.getItem().finishUsingItem(creativeCan, helper.getLevel(), creative);
        require(retained.is(creativeCan.getItem()) && retained.getCount() == 1, "Creative can was consumed");
        require(creative.getInventory().countItem(result.getItem()) == 0, "Creative consumption duplicated an empty can");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void chumOnStickIsAlwaysEdibleWithExactDurationEffectAndRemainder(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(20);
        var food = stack("standalone_multi_item_food_10010", 2);
        require(food.get(DataComponents.FOOD) != null, "Chum on a stick is not edible");
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        require(food.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Always-edible source Chum rejected a full player");
        require(food.getItem().getUseDuration(food, player) == 40, "Source nutrition5 must take40 ticks");
        var result = food.getItem().finishUsingItem(food, helper.getLevel(), player);
        require(result.getCount() == 1 && player.getInventory().countItem(Items.STICK) == 1,
            "Chum consumption must return one stick while retaining the second meal");
        require(player.hasEffect(MobEffects.HUNGER) && player.getEffect(MobEffects.HUNGER).getAmplifier() == 4,
            "Source guaranteed Hunger amplifier4 was not applied");
        require(PlayerFoodTracker.snapshot(player).dehydration() == 20, "Source Chum dehydration20 changed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void sourceNegativeDurationPillsDoNotSilentlyRemoveExistingEffects(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(20);
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
        for (int metadata : new int[] {31003, 31004}) {
            var pill = stack("standalone_multi_item_food_" + metadata, 1);
            require(pill.get(DataComponents.FOOD) != null, "Source pill is not consumable");
            require(pill.getItem().getUseDuration(pill, player) == 16, "Zero-nutrition source pill duration must be16");
            pill.getItem().finishUsingItem(pill, helper.getLevel(), player);
        }
        require(player.hasEffect(MobEffects.CONFUSION) && player.hasEffect(MobEffects.BLINDNESS),
            "UT3056 duration<=0 early return was incorrectly replaced with effect removal");
        helper.succeed();
    }

    private static ItemStack stack(String path, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)), count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
