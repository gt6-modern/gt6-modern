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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** BlockStones STONE0 and BRICK3 must remain distinct actual inventories/world blocks. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BasaltBrickIdentityGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void existingBasaltStoneFallbackKeepsItsOwnPlaceAndDropIdentity(GameTestHelper helper) {
        exercise(helper, "basalt");
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void basaltBrickFallbackHasARealDistinctItemBlockAndCanonicalDrop(GameTestHelper helper) {
        exercise(helper, "basalt_bricks");
    }
    private static void exercise(GameTestHelper helper, String path) {
        var id = ResourceLocation.parse("gt6modern:" + path);
        var block = BuiltInRegistries.BLOCK.get(id);
        check(block != Blocks.AIR && BuiltInRegistries.ITEM.getKey(block.asItem()).equals(id),
            "Source basalt fallback must have its own actual BlockItem identity: " + id);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var level = helper.getLevel();
        var anchor = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(anchor.getX() + 2, anchor.getY() + 2, anchor.getZ() + 2);
        level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(anchor.above(), Blocks.AIR.defaultBlockState());
        var stack = new ItemStack(block, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(anchor).add(0, .5, 0), Direction.UP, anchor, false));
        var placed = level.getBlockState(anchor.above());
        check(placed.is(block) && stack.getCount() == 1, "Actual placement must retain basalt form and consume one item");
        var drops = Block.getDrops(placed, level, anchor.above(), null, player, ItemStack.EMPTY);
        check(drops.size() == 1 && drops.getFirst().getCount() == 1
            && ItemStack.isSameItemSameComponents(drops.getFirst(), new ItemStack(block)),
            "Basalt fallback must drop its own canonical form, never the other form: " + id);
        helper.succeed();
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
