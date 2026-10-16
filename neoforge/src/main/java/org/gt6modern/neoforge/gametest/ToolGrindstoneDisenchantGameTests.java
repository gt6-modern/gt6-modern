// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolGrindstoneDisenchantGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void tenRealClicksRemoveVanillaEnchantmentWithoutConsumingAbrasive(GameTestHelper helper) {
        disenchant(helper, false);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void realDisenchantingReturnsSourceRoundedUpEnchantmentExperience(GameTestHelper helper) {
        disenchant(helper, true);
    }
    private static void disenchant(GameTestHelper helper, boolean checkExperience) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32703")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        var hit = new BlockHitResult(new Vec3(pos.getX() + .9, pos.getY() + 1, pos.getZ() + .9), Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SANDSTONE));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(7);
        sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SHARPNESS), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        for (int click = 0; click < 9; click++) {
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        }
        if (!player.getMainHandItem().isEnchanted()) {
            throw new GameTestAssertException("grindstone removed enchantments before its source tenth click");
        }
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        int restored = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.IRON_SWORD) && !stack.isEnchanted() && stack.getDamageValue() == 7) restored += stack.getCount();
        }
        if (restored != 1) throw new GameTestAssertException("real grindstone tenth click did not return exactly one disenchanting result");
        int abrasive = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_grindstone").getInt("abrasive");
        if (abrasive != 8) throw new GameTestAssertException("disenchanting incorrectly spent a sharpening abrasive use");
        if (checkExperience) {
            // Legacy Sharpness1 minimum enchantability=1; UT2356–2370 ceil(sum/2)=1.
            int experience = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                new net.minecraft.world.phys.AABB(pos).inflate(2)).stream()
                .mapToInt(net.minecraft.world.entity.ExperienceOrb::getValue).sum();
            if (experience != 1) throw new GameTestAssertException("real disenchanting did not spawn the source one experience point");
        }
        helper.succeed();
    }
}
