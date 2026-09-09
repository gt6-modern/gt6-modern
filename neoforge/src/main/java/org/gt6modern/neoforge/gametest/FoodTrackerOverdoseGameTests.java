// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodTrackerOverdoseGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualOverdoseDeathMessagesRemainTranslatableOnTheReceivingClient(GameTestHelper helper) {
        String[] types = {"alcohol", "caffeine", "dehydration", "sugar", "fat"};
        for (int index = 0; index < types.length; index++) {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            int[] values = new int[6];
            values[index] = 100;
            PlayerFoodTracker.change(player, new FoodTrackerState.Values(values[0], values[1], values[2], values[3], values[4], values[5]));
            PlayerFoodTracker.tick(player, 50);
            var source = player.getLastDamageSource();
            if (source == null) throw new GameTestAssertException("Overdose fixture caused no damage " + types[index]);
            var message = source.getLocalizedDeathMessage(player);
            if (!(message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translated)
                || !translated.getKey().equals("death.attack.gt6modern." + types[index])
                || translated.getArgs().length != 1) {
                throw new GameTestAssertException("Actual overdose death message embeds server-language text " + types[index]);
            }
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void alcoholOverdoseBypassesActualArmorAndResistance(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(20);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
        PlayerFoodTracker.change(player, new FoodTrackerState.Values(100, 0, 0, 0, 0, 0));
        PlayerFoodTracker.tick(player, 50);
        if (player.getHealth() != 18.0F) throw new GameTestAssertException(
            "Legacy absolute overdose damage was reduced by armor/resistance: " + player.getHealth());
        helper.succeed();
    }
}
