// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolThermalProtection;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolThermalExceptionsGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceBlazeExceptionProtectsHeatOnly(GameTestHelper helper) { entity(helper, EntityType.BLAZE); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceWitherExceptionProtectsHeatOnly(GameTestHelper helper) { entity(helper, EntityType.WITHER); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceZombiePigmanSuccessorProtectsHeatOnly(GameTestHelper helper) { entity(helper, EntityType.ZOMBIFIED_PIGLIN); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceMagmaCubeExceptionProtectsHeatOnly(GameTestHelper helper) { entity(helper, EntityType.MAGMA_CUBE); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceGhastExceptionProtectsHeatOnly(GameTestHelper helper) { entity(helper, EntityType.GHAST); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualFireResistanceProtectsHeatButNeverFrost(GameTestHelper helper) {
        var wearer = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        wearer.setNoAi(true);
        wearer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        require(ToolThermalProtection.protects(wearer, 600) && !ToolThermalProtection.protects(wearer, 240), "actual fire resistance did not preserve source heat-only immunity");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualCreativeCapabilityProtectsBothAndSurvivalDoesNot(GameTestHelper helper) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.CREATIVE);
        require(ToolThermalProtection.protects(player, 600) && ToolThermalProtection.protects(player, 240), "actual creative ability did not protect both temperature extremes");
        player.setGameMode(GameType.SURVIVAL);
        require(!ToolThermalProtection.protects(player, 600) && !ToolThermalProtection.protects(player, 240), "thermal immunity followed a mock virtual isCreative instead of actual survival capabilities");
        helper.succeed();
    }
    private static <T extends Mob> void entity(GameTestHelper helper, EntityType<T> type) {
        var entity = helper.spawn(type, new BlockPos(2, 1, 2));
        entity.setNoAi(true);
        require(ToolThermalProtection.protects(entity, 600) && !ToolThermalProtection.protects(entity, 240), "actual vanilla entity lost its source heat-only exception");
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
