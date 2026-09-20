// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

public final class ToolBasinBlock extends ToolMoldBlock {
    public static final MapCodec<ToolBasinBlock> CODEC = simpleCodec(ToolBasinBlock::new);
    public ToolBasinBlock(BlockBehaviour.Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(Block.box(14, 1, 1, 15, 15, 15), Block.box(1, 1, 14, 15, 15, 15),
            Block.box(1, 1, 1, 2, 15, 15), Block.box(1, 1, 1, 15, 15, 2), Block.box(1, 1, 1, 15, 2, 15));
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ToolBasinBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.TOOL_BASIN.get(), ToolMoldBlockEntity::serverTick);
    }
}
