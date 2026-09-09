// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.CatalogMaterialFormBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Packet serialization requires an actual level and its registry access. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class MaterialPresentationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void everySourceColorSurvivesActualBlockItemPlacementAndLoot(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlockAndUpdate(anchor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        for (String path : java.util.List.of("asphalt", "cfoam", "cfoam_fresh", "concrete",
                "concrete_reinforced", "glass", "glass_glow")) {
            var block = Gt6Blocks.catalogStandaloneBlocks().get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)).get();
            for (int color = 0; color < 16; color++) {
                var stack = new net.minecraft.world.item.ItemStack(block);
                var component = new net.minecraft.world.item.component.BlockItemStateProperties(
                    java.util.Map.of("color", Integer.toString(color)));
                stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, component);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                helper.getLevel().setBlockAndUpdate(anchor.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                var result = stack.useOn(new net.minecraft.world.item.context.UseOnContext(player,
                    net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                        net.minecraft.world.phys.Vec3.atCenterOf(anchor), net.minecraft.core.Direction.UP, anchor, false)));
                helper.assertTrue(result.consumesAction(), "Color block must place through its real BlockItem");
                var placed = helper.getLevel().getBlockState(anchor.above());
                helper.assertTrue(placed.is(block) && placed.getValue(
                    org.gt6modern.neoforge.block.CatalogColoredBlock.COLOR) == color, "Placed color lost: " + path + "/" + color);
                var drops = net.minecraft.world.level.block.Block.getDrops(placed, helper.getLevel(), anchor.above(), null,
                    player, net.minecraft.world.item.ItemStack.EMPTY);
                helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 1
                    && drops.getFirst().is(block.asItem())
                    && component.equals(drops.getFirst().get(net.minecraft.core.component.DataComponents.BLOCK_STATE)),
                    "Loot must preserve exact color: " + path + "/" + color);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void connectedBarsUseNativeNeighbourStateAndDropExactlyOneItem(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.getLevel().setBlockAndUpdate(pos.east(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for (String material : java.util.List.of("wood", "brass", "steel", "titanium", "tungstensteel", "adamantium")) {
            var block = Gt6Blocks.catalogStandaloneBlocks().get(ResourceLocation.fromNamespaceAndPath("gt6modern", "bars_" + material)).get();
            helper.getLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            var stack = new net.minecraft.world.item.ItemStack(block);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos.below()),
                    net.minecraft.core.Direction.UP, pos.below(), false)));
            var placed = helper.getLevel().getBlockState(pos);
            helper.assertTrue(placed.is(block) && placed.getValue(net.minecraft.world.level.block.PipeBlock.EAST),
                "Bars must visually connect to their actual east neighbour: " + material);
            var drops = net.minecraft.world.level.block.Block.getDrops(placed, helper.getLevel(), pos, null, player,
                net.minecraft.world.item.ItemStack.EMPTY);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                "Bars must drop exactly one own item: " + material);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void placedMaterialUpdatesCarryTheNewIdentity(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        var block = Gt6Blocks.catalogFormBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "form_block_solid")
        ).get();
        helper.setBlock(pos, block);
        var server = (CatalogMaterialFormBlockEntity) helper.getBlockEntity(pos);
        var client = new CatalogMaterialFormBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        for (String material : new String[] {"gt6modern:copper", "gt6modern:gold"}) {
            server.setMaterialId(material);
            var packet = server.getUpdatePacket();
            helper.assertTrue(packet != null, "Placed material must provide an update packet");
            client.handleUpdateTag(packet.getTag(), helper.getLevel().registryAccess());
            helper.assertTrue(material.equals(client.materialId()), "Packet must carry current material " + material);
        }
        helper.succeed();
    }
}
