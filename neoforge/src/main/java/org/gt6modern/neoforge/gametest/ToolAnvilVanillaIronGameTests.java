// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Cross-domain compatibility gate for the legacy OreDictionary vanilla iron alias. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilVanillaIronGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void actualTopAcceptsVanillaIronThroughItsLegacyMaterialAlias(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")
        ).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(absolute.getX() + 2, absolute.getY(), absolute.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 2));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
        if (!player.getMainHandItem().isEmpty()) {
            throw new GameTestAssertException(
                "vanilla iron did not resolve through the legacy c:ingots/iron material alias");
        }
        helper.succeed();
    }
}
