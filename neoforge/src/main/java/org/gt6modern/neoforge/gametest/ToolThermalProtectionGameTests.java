// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolThermalProtection;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolThermalProtectionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualHeatSuitProtectsHeatButNotFrost(GameTestHelper helper) { suit(helper, "heat", 600, 240); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualFrostSuitProtectsFrostButNotHeat(GameTestHelper helper) { suit(helper, "frost", 240, 600); }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualUniversalSuitProtectsBothTemperatureExtremes(GameTestHelper helper) {
        var entity = wearer(helper, "universal");
        require(ToolThermalProtection.protects(entity, 600) && ToolThermalProtection.protects(entity, 240), "actual universal suit lost heat or frost membership");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void mixedHeatAndUniversalPiecesRemainProtectedAtAnyItemWear(GameTestHelper helper) {
        var entity = wearer(helper, "heat");
        ItemStack chest = armor("universal", "chest");
        chest.setDamageValue(99);
        entity.setItemSlot(EquipmentSlot.CHEST, chest);
        require(ToolThermalProtection.protects(entity, 600), "source wildcard membership rejected mixed or worn actual equipment");
        entity.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        require(!ToolThermalProtection.protects(entity, 600), "incomplete thermal suit incorrectly protected a missing slot");
        helper.succeed();
    }
    private static void suit(GameTestHelper helper, String family, long protectedTemperature, long otherTemperature) {
        var entity = wearer(helper, family);
        require(ToolThermalProtection.protects(entity, protectedTemperature), "actual equipped source suit did not grant its temperature protection");
        require(!ToolThermalProtection.protects(entity, otherTemperature), "source suit incorrectly granted the other temperature protection");
        helper.succeed();
    }
    private static LivingEntity wearer(GameTestHelper helper, String family) {
        var entity = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        entity.setNoAi(true);
        entity.setItemSlot(EquipmentSlot.HEAD, armor(family, "head"));
        entity.setItemSlot(EquipmentSlot.CHEST, armor(family, "chest"));
        entity.setItemSlot(EquipmentSlot.LEGS, armor(family, "legs"));
        entity.setItemSlot(EquipmentSlot.FEET, armor(family, "boots"));
        return entity;
    }
    private static ItemStack armor(String family, String part) {
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_armor_hazmat_" + family + "_" + part)));
        require(!item.isEmpty(), "actual existing thermal armor identity is missing");
        return item;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
