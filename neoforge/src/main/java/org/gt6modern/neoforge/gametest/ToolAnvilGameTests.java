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
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void anvilTopPlayerActionAcceptsAndReturnsItsInput(GameTestHelper helper) {
        // MultiTileEntityAnvil.onBlockActivated3: top click inserts matching held materials;
        // empty hand retrieves that same slot. A generic machine shell cannot perform either action.
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")
        ).get().defaultBlockState());
        var absolute = helper.absolutePos(pos);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(absolute.getX() + 2, absolute.getY(), absolute.getZ());
        var copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, copper);
        var top = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
            InteractionHand.MAIN_HAND, top);
        if (!player.getMainHandItem().isEmpty()) {
            throw new GameTestAssertException("anvil top action did not accept the held iron input");
        }
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
            InteractionHand.MAIN_HAND, top);
        int returned = player.getInventory().items.stream()
            .filter(stack -> ItemStack.isSameItemSameComponents(stack, copper))
            .mapToInt(ItemStack::getCount).sum();
        if (returned != 2) {
            throw new GameTestAssertException("anvil empty-hand action did not return exactly its two copper ingots");
        }
        helper.succeed();
    }
}
