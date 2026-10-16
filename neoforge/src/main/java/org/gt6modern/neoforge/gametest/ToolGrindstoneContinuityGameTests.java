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

/** Source GrindStone 95-99 resets its ten-click sequence on an empty hand. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolGrindstoneContinuityGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
        timeoutTicks = 30)
    public void emptyHandInterruptsNineActualClicksBeforeAnotherToolCanComplete(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32703")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        var hit = new BlockHitResult(new Vec3(pos.getX() + .9, pos.getY() + 1, pos.getZ() + .9),
            Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SANDSTONE));
        use(helper, player, hit);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SHARPNESS), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        for (int click = 0; click < 9; click++) use(helper, player, hit);
        require(player.getMainHandItem().isEnchanted(),
            "grindstone completed before its source tenth continuous click");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(helper, player, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        use(helper, player, hit);
        require(player.getMainHandItem().isEnchanted(),
            "empty-hand interruption failed to reset the source continuous click sequence");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player,
            BlockHitResult hit) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
            InteractionHand.MAIN_HAND, hit);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
