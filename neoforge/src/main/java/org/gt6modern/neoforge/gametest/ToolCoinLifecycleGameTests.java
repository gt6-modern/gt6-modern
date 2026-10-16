// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinLifecycleGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void breakingTheActualPileDropsItsEngravedCoinExactlyOnce(GameTestHelper helper) {
        var fixture = place(helper);
        helper.getLevel().destroyBlock(fixture.pos(), true, fixture.player());
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(fixture.pos()).inflate(1));
        long count = drops.stream().filter(drop -> CoinItemStateAdapter.read(drop.getItem())
            .filter(fixture.state()::equals).isPresent()).mapToLong(drop -> drop.getItem().getCount()).sum();
        if (count != 1 || drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum() != 1) {
            throw new GameTestAssertException("actual coin break did not drop its exact engraved state once");
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void emptyHandCollectsOneCoinAndRemovesTheEmptyPile(GameTestHelper helper) {
        var fixture = place(helper);
        fixture.player().gameMode.useItemOn(fixture.player(), helper.getLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND, top(fixture.pos()));
        long count = fixture.player().getInventory().items.stream()
            .filter(stack -> CoinItemStateAdapter.read(stack).filter(fixture.state()::equals).isPresent())
            .mapToLong(ItemStack::getCount).sum();
        if (count != 1 || !helper.getLevel().getBlockState(fixture.pos()).isAir()) {
            throw new GameTestAssertException("empty hand did not collect exactly one engraved coin and clear its pile");
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void anotherEngravingCannotMergeOrFallThroughToAdjacentPlacement(GameTestHelper helper) {
        var fixture = place(helper);
        ItemStack other = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/placeable/32700")));
        CoinItemStateAdapter.write(other, new CoinItemState(1, fixture.state().materialId(), true,
            fixture.state().backRows(), fixture.state().frontRows()));
        fixture.player().setItemInHand(InteractionHand.MAIN_HAND, other);
        fixture.player().gameMode.useItemOn(fixture.player(), helper.getLevel(), other,
            InteractionHand.MAIN_HAND, top(fixture.pos()));
        if (fixture.player().getMainHandItem().getCount() != 1
            || !helper.getLevel().getBlockState(fixture.pos().above()).isAir()) {
            throw new GameTestAssertException("different coin engraving merged or fell through into a new placement");
        }
        helper.succeed();
    }
    private record Fixture(BlockPos pos, ServerPlayer player, CoinItemState state) { }
    private static BlockHitResult top(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
    }
    private static Fixture place(GameTestHelper helper) {
        BlockPos support = new BlockPos(3, 1, 3);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(support.above(), Blocks.AIR);
        helper.setBlock(support.above(2), Blocks.AIR);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var absolute = helper.absolutePos(support);
        player.setPos(absolute.getX() + 2, absolute.getY() + 1, absolute.getZ() + .5);
        var front = java.util.stream.IntStream.range(0, 16).map(row -> 1 << row).boxed().toList();
        var back = java.util.stream.IntStream.range(0, 16).map(row -> 65535 ^ (1 << row)).boxed().toList();
        var state = new CoinItemState(1, MaterialId.gt6Modern("copper"), true, front, back);
        ItemStack coin = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/placeable/32700")));
        CoinItemStateAdapter.write(coin, state);
        player.setItemInHand(InteractionHand.MAIN_HAND, coin);
        player.gameMode.useItemOn(player, helper.getLevel(), coin, InteractionHand.MAIN_HAND, top(absolute));
        return new Fixture(absolute.above(), player, state);
    }
}
