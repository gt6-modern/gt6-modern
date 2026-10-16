// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodVanillaTrackerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 80)
    public void actualAppleFinishAppliesSourceSugarOnceAndInterruptedUseDoesNothing(GameTestHelper helper) {
        // LoaderItemData146 -> Crops488 -> RM776 -> GT_API_Proxy996-1007.
        // Actual vanilla use must finish through its native event, not a direct finishUsingItem call.
        var eating = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        eating.setGameMode(GameType.SURVIVAL);
        eating.getFoodData().setFoodLevel(10);
        eating.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 2));
        var interrupted = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        interrupted.setGameMode(GameType.SURVIVAL);
        interrupted.getFoodData().setFoodLevel(10);
        interrupted.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 2));
        require(!eating.getAbilities().instabuild && !interrupted.getAbilities().instabuild, "Fixture is not survival");
        eating.getMainHandItem().use(helper.getLevel(), eating, InteractionHand.MAIN_HAND);
        interrupted.getMainHandItem().use(helper.getLevel(), interrupted, InteractionHand.MAIN_HAND);
        require(eating.isUsingItem() && interrupted.isUsingItem(), "Vanilla apple fixture did not start native use");
        helper.runAfterDelay(4, interrupted::stopUsingItem);
        // GameTest mock players are outside the server player-list tick path. Invoke the protected
        // vanilla completion transition at the apple's normal duration; NeoForge patches that exact
        // method to fire LivingEntityUseItemEvent.Finish after Item#finishUsingItem.
        helper.runAfterDelay(32, () -> completeNativeUse(eating));
        helper.runAfterDelay(34, () -> {
            require(eating.getMainHandItem().getCount() == 1 && eating.getFoodData().getFoodLevel() == 14,
                "Vanilla apple did not actually finish its native consumption: count="
                    + eating.getMainHandItem().getCount() + ", food=" + eating.getFoodData().getFoodLevel()
                    + ", using=" + eating.isUsingItem() + ", remaining=" + eating.getUseItemRemainingTicks());
            require(PlayerFoodTracker.snapshot(eating).sugar() == 8, "Vanilla apple source sugar was not applied exactly once");
            require(interrupted.getMainHandItem().getCount() == 2 && interrupted.getFoodData().getFoodLevel() == 10,
                "Interrupted vanilla consumption changed food or inventory");
            require(PlayerFoodTracker.snapshot(interrupted).sugar() == 0, "Interrupted use applied source sugar");
            helper.succeed();
        });
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 80)
    public void actualBeefFinishAppliesFoodLoaderFatOnce(GameTestHelper helper) {
        // LoaderItemData494 -> Food432-435 -> CS1596 -> GT_API_Proxy996-1007.
        var eating = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        eating.setGameMode(GameType.SURVIVAL);
        eating.getFoodData().setFoodLevel(10);
        eating.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 2));
        eating.getMainHandItem().use(helper.getLevel(), eating, InteractionHand.MAIN_HAND);
        require(eating.isUsingItem(), "Vanilla beef fixture did not start native use");
        helper.runAfterDelay(32, () -> completeNativeUse(eating));
        helper.runAfterDelay(34, () -> {
            require(eating.getMainHandItem().getCount() == 1 && eating.getFoodData().getFoodLevel() == 13,
                "Vanilla beef did not actually finish its native consumption");
            require(PlayerFoodTracker.snapshot(eating).fat() == 16,
                "Vanilla beef source fat was not applied exactly once");
            helper.succeed();
        });
    }

    private static void completeNativeUse(net.minecraft.world.entity.LivingEntity entity) {
        try {
            var method = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("completeUsingItem");
            method.setAccessible(true);
            method.invoke(entity);
        } catch (ReflectiveOperationException exception) {
            throw new GameTestAssertException("Could not invoke native item-use completion: " + exception);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
