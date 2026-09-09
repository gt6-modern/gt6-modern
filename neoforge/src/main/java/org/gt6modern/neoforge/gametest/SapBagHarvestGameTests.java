// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.block.TreeHoleBlock;
import org.gt6modern.neoforge.block.TreeHoleBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SapBagHarvestGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void placedSapBagAutomaticallyCollectsRealRegeneratedRubber(GameTestHelper helper) {
        BlockPos base = new BlockPos(3, 2, 3);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 11; y++) for (int z = -2; z <= 2; z++) {
            helper.setBlock(base.offset(x, y, z), Blocks.AIR);
        }
        helper.setBlock(base.below(), Blocks.DIRT);
        var sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(OverworldTrees.Species.RUBBER.saplingBlock());
        helper.setBlock(base, sapling);
        var random = RandomSource.create(6L);
        for (int n = 0; n < 2; n++) if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(base),
                helper.getBlockState(base), random)) throw new GameTestAssertException("rubber growth fixture failed");
        TreeHoleBlockEntity found = null;
        for (int dy = 1; dy <= 3; dy++) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(base.above(dy))) instanceof TreeHoleBlockEntity hole) found = hole;
        }
        if (found == null) throw new GameTestAssertException("grown rubber lacks source endpoint");
        final TreeHoleBlockEntity hole = found;
        var face = hole.getBlockState().getValue(TreeHoleBlock.FACING);
        for (int tick = 0; tick < 60_000 && !hole.available(face); tick++) {
            TreeHoleBlockEntity.serverTick(helper.getLevel(), hole.getBlockPos(), hole.getBlockState(), hole);
        }
        if (!hole.available(face)) throw new GameTestAssertException("healthy source never regenerated");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var bagItem = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/placeable/32736")));
        player.setItemInHand(InteractionHand.MAIN_HAND, bagItem);
        bagItem.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(hole.getBlockPos()), face, hole.getBlockPos(), false)));
        var bagPos = hole.getBlockPos().relative(face);
        if (!BuiltInRegistries.BLOCK.getKey(helper.getLevel().getBlockState(bagPos).getBlock())
                .equals(ResourceLocation.parse("gt6modern:machine/placeable/32736"))) {
            throw new GameTestAssertException("SapBag BlockItem placement failed");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(3, () -> {
            helper.getLevel().getBlockState(bagPos).useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(bagPos), face, bagPos, false));
            int count = player.getInventory().items.stream().filter(stack -> stack.is(hole.resinItem().getItem()))
                .mapToInt(ItemStack::getCount).sum();
            if (count != 1 || hole.available(face)) throw new GameTestAssertException(
                "placed SapBag failed automatic source-to-bag-to-player resin transfer: count=" + count);
            for (int tick = 0; tick < 60_000 && !hole.available(face); tick++) {
                TreeHoleBlockEntity.serverTick(helper.getLevel(), hole.getBlockPos(), hole.getBlockState(), hole);
            }
            if (!hole.available(face)) throw new GameTestAssertException("source failed second regeneration");
            var bag = (org.gt6modern.neoforge.block.SapBagBlockEntity) helper.getLevel().getBlockEntity(bagPos);
            org.gt6modern.neoforge.block.SapBagBlockEntity.serverTick(helper.getLevel(), bagPos, bag.getBlockState(), bag);
            helper.getLevel().destroyBlock(bagPos, true);
            if (!helper.getLevel().isEmptyBlock(bagPos)) throw new GameTestAssertException("breaking full SapBag resurrected its block");
            helper.succeed();
        });
    }
}
