// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Checks the existing temporary self-drop policy, not a migration of legacy PrefixBlock drops. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerOreHarvestGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void everyCarrierHasOneIdentityPreservingLoadedLootDrop(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(entry.id().toString()));
            if (!pickaxe.isCorrectToolForDrops(block.defaultBlockState())) {
                throw new GameTestAssertException("Layer carrier lacks live pickaxe eligibility: " + entry.id());
            }
            var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), pos, null, player, pickaxe);
            if (drops.size() != 1 || drops.getFirst().getCount() != 1 || !drops.getFirst().is(block.asItem())) {
                throw new GameTestAssertException("Expected one identity-preserving carrier drop for " + entry.id()
                    + ", got " + drops);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void everyCarrierCanBeSurvivalMinedWithoutLossOrDuplication(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        AABB area = new AABB(pos).inflate(1.5);
        level.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        try {
            for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
                level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(entry.id().toString()));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                level.setBlock(pos, block.defaultBlockState(), 2);
                if (!player.gameMode.destroyBlock(pos) || !level.getBlockState(pos).isAir()) {
                    throw new GameTestAssertException("Survival player could not mine " + entry.id());
                }
                var drops = level.getEntitiesOfClass(ItemEntity.class, area);
                int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
                if (count != 1 || drops.stream().anyMatch(entity -> !entity.getItem().is(block.asItem()))) {
                    throw new GameTestAssertException("Survival mining " + entry.id() + " produced " + count
                        + " items or changed carrier identity");
                }
            }
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        }
        helper.succeed();
    }
}
