// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Native item-pipeline fixtures use actual registered blocks and capabilities. */
final class B04ItemPipelineTestSupport {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos SOURCE = new BlockPos(4, 4, 4);
    private B04ItemPipelineTestSupport() { }
    static Block endpoint() {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/10060")).get();
    }
    static Block segment() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:longdistpipe_01"));
    }
    static Line line(GameTestHelper helper, Direction facing, BlockState output) {
        Direction back = facing.getOpposite();
        BlockPos segment = SOURCE.relative(back), target = SOURCE.relative(back, 2), inventory = SOURCE.relative(back, 3);
        helper.setBlock(SOURCE, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        helper.setBlock(segment, segment());
        helper.setBlock(target, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        helper.setBlock(inventory, output);
        return new Line(SOURCE, segment, target, inventory);
    }
    static Line line(GameTestHelper helper) {
        return line(helper, Direction.WEST, Blocks.CHEST.defaultBlockState());
    }
    static IItemHandler cap(GameTestHelper helper, BlockPos relative, Direction side) {
        IItemHandler result = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(relative), side);
        require(result != null, "Missing actual item handler at " + relative + " side " + side);
        return result;
    }
    static LongDistanceItemPipelineBlockEntity endpoint(GameTestHelper helper, BlockPos relative) {
        var result = helper.getBlockEntity(relative);
        require(result instanceof LongDistanceItemPipelineBlockEntity, "10060 did not create its dedicated BlockEntity");
        return (LongDistanceItemPipelineBlockEntity) result;
    }
    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    record Line(BlockPos source, BlockPos segment, BlockPos target, BlockPos output) {
        void clear(GameTestHelper helper) {
            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(segment, Blocks.AIR);
            helper.setBlock(target, Blocks.AIR);
            helper.setBlock(output, Blocks.AIR);
        }
    }
}
