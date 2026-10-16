// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinageHammerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualTopHammerProducesOneMaterialCoinAndChargesSourceWork(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32701")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "plate_tiny", 1));
        var side = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, side);
        require(player.getMainHandItem().isEmpty(), "coin hammer prerequisite did not insert the actual tiny plate");
        ItemStack hammer = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(hammer, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        var top = new BlockHitResult(new Vec3(pos.getX() + .5, pos.getY() + .75, pos.getZ() + .5), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, top);
        player.getInventory().selected = 8;
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, side);
        var coins = player.getInventory().items.stream().filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())
            .equals(ResourceLocation.parse("gt6modern:machine/placeable/32700"))).toList();
        require(coins.stream().mapToInt(ItemStack::getCount).sum() == 1,
            "actual top hammer did not convert one tiny plate into exactly one existing coin");
        var coin = CoinItemStateAdapter.read(coins.getFirst()).orElseThrow();
        require(coin.materialId().equals(MaterialId.gt6Modern("iron")) && !coin.unique()
            && coin.frontRows().stream().allMatch(row -> row == 0) && coin.backRows().stream().allMatch(row -> row == 0),
            "fresh coinage did not preserve material and source blank two-face engraving");
        // Mold callback work 2000, hardhammer callback damage 100: ceil(2000*100/10000)=20.
        require(ToolItemStateAdapter.read(hammer).orElseThrow().damage() == 5_020,
            "successful coinage did not charge source twenty internal wear units");
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
