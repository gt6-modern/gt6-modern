// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real survival harvest path for every active Overworld ore carrier. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OverworldOreMiningGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 200)
    public void everyCatalogCarrierCanBeMinedWithoutLossOrDuplication(GameTestHelper helper) {
        var ids = new TreeSet<ResourceLocation>();
        for (var vein : StarterOverworldOreVeins.catalog().definitions()) {
            for (var material : vein.materials().distinctMaterials()) {
                for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                    ids.add(ResourceLocation.fromNamespaceAndPath("gt6modern", host + material.value().path() + "_ore"));
                }
            }
        }
        for (var ore : OverworldSmallOres.catalog().definitions()) {
            for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                ids.add(ResourceLocation.fromNamespaceAndPath("gt6modern",
                    host + "small_" + ore.primaryMaterial().value().path() + "_ore"));
            }
        }
        var level = helper.getLevel();
        var player = FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos target = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(target.below(), Blocks.STONE.defaultBlockState(), 2);
        AABB dropsArea = new AABB(target).inflate(1.5);
        try {
            for (var id : ids) {
                level.getEntitiesOfClass(ItemEntity.class, dropsArea).forEach(ItemEntity::discard);
                var supplier = Gt6Blocks.oreBlocks().get(id);
                if (supplier == null) throw new GameTestAssertException("Missing carrier " + id);
                var block = supplier.get();
                boolean sediment = id.getPath().startsWith("gravel_") || id.getPath().startsWith("sand_");
                player.setItemInHand(InteractionHand.MAIN_HAND,
                    new ItemStack(sediment ? Items.DIAMOND_SHOVEL : Items.DIAMOND_PICKAXE));
                level.setBlock(target, block.defaultBlockState(), 2);
                // ServerPlayerGameMode is the player's real survival harvest
                // path, including tool eligibility and the generated loot table.
                if (!player.gameMode.destroyBlock(target) || !level.getBlockState(target).isAir()) {
                    throw new GameTestAssertException("Player could not mine " + id);
                }
                var drops = level.getEntitiesOfClass(ItemEntity.class, dropsArea);
                int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
                if (count != 1 || drops.stream().anyMatch(entity -> !entity.getItem().is(block.asItem()))) {
                    throw new GameTestAssertException("Expected one D092/self-drop carrier for " + id + ", count=" + count);
                }
            }
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.getEntitiesOfClass(ItemEntity.class, dropsArea).forEach(ItemEntity::discard);
        }
        helper.succeed();
    }
}
