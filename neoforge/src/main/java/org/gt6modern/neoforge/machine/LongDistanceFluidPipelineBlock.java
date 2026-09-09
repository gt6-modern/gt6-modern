// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class LongDistanceFluidPipelineBlock extends BaseEntityBlock {
    public static final MapCodec<LongDistanceFluidPipelineBlock> CODEC = simpleCodec(LongDistanceFluidPipelineBlock::new);
    public LongDistanceFluidPipelineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.UP));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LongDistanceFluidPipelineBlockEntity(pos, state);
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack held,
            BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        return FluidPipelineToolInteraction.use(level, pos, player, hand, held, hit);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        // TileEntityBase09FacingSingle.onPlaced / UT.Code.getSideForPlayerPlacing: exact 65-degree threshold.
        var player = context.getPlayer();
        Direction facing = player == null ? Direction.UP : player.getXRot() >= 65 ? Direction.UP
            : player.getXRot() <= -65 ? Direction.DOWN : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        LongDistanceFluidPipelines.changed(level, pos);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) LongDistanceFluidPipelines.removed(level, pos);
        super.onRemove(state, level, pos, replacement, moved);
    }
}
