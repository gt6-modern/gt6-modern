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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinPlacementGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void actualCoinPlacementAndPickPreserveBothEngravedFaces(GameTestHelper helper) {
        BlockPos support = new BlockPos(3, 1, 3);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(support.above(), Blocks.AIR);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var absolute = helper.absolutePos(support);
        player.setPos(absolute.getX() + 2, absolute.getY() + 1, absolute.getZ() + .5);
        ItemStack coin = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:machine/placeable/32700")), 2);
        var front = java.util.stream.IntStream.range(0, 16).map(row -> 1 << row).boxed().toList();
        var back = java.util.stream.IntStream.range(0, 16).map(row -> 65535 ^ (1 << row)).boxed().toList();
        var expected = new CoinItemState(1, MaterialId.gt6Modern("copper"), true, front, back);
        CoinItemStateAdapter.write(coin, expected);
        player.setItemInHand(InteractionHand.MAIN_HAND, coin);
        var placement = player.gameMode.useItemOn(player, helper.getLevel(), coin, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
        var placedPos = absolute.above();
        var placed = helper.getLevel().getBlockState(placedPos);
        ItemStack picked = placed.getBlock().getCloneItemStack(helper.getLevel(), placedPos, placed);
        if (!CoinItemStateAdapter.read(picked).filter(expected::equals).isPresent()
            || picked.getCount() != 1 || player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("actual placed coin lost state/count: placement=" + placement
                + ", block=" + placed + ", entity=" + helper.getLevel().getBlockEntity(placedPos)
                + ", itemClass=" + coin.getItem().getClass().getName()
                + ", picked=" + picked + ", pickedState=" + CoinItemStateAdapter.read(picked)
                + ", held=" + player.getMainHandItem().getCount() + ", creative=" + player.getAbilities().instabuild);
        }
        helper.succeed();
    }
}
