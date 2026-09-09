// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodTrackerGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void countersSurviveActualPlayerNbtRoundTrip(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var values = new FoodTrackerState.Values(10, 20, 30, 40, 50, 60);
        PlayerFoodTracker.change(player, values);
        require(PlayerFoodTracker.snapshot(player).equals(values), "Food tracker change did not persist six counters");
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        var restored = helper.makeMockPlayer(GameType.SURVIVAL);
        restored.load(saved);
        require(PlayerFoodTracker.snapshot(restored).equals(values), "Food tracker lost counters across real player NBT");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void legacyCounterThresholdsApplyRealEffectsAndKeepRadiation(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        PlayerFoodTracker.change(player, new FoodTrackerState.Values(50, 50, 25, 25, 25, 25));
        PlayerFoodTracker.tick(player, 50);
        require(player.hasEffect(MobEffects.DAMAGE_BOOST) && player.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 1,
            "Alcohol threshold did not apply real strength II");
        require(player.hasEffect(MobEffects.CONFUSION) && player.hasEffect(MobEffects.DIG_SPEED)
            && player.hasEffect(MobEffects.WEAKNESS), "Alcohol/caffeine effects were not applied");
        require(player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.JUMP)
            && player.hasEffect(MobEffects.DAMAGE_RESISTANCE) && player.hasEffect(MobEffects.POISON),
            "Nutrition/radiation threshold effects were not applied");
        PlayerFoodTracker.tick(player, 100);
        require(PlayerFoodTracker.snapshot(player).equals(new FoodTrackerState.Values(49, 49, 24, 24, 24, 25)),
            "Counter decay differed from source five-decay/radiation-retained behavior");
        helper.succeed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
