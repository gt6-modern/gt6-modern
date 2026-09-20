// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Source molten faucet. Facing points towards the feeding crucible. */
public final class ToolFaucetBlock extends BaseEntityBlock {
    public static final MapCodec<ToolFaucetBlock> CODEC = simpleCodec(ToolFaucetBlock::new);
    public ToolFaucetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction towardHost = FluidTapBlock.facingTowardHost(context.getClickedFace());
        return towardHost == null ? null
            : defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, towardHost);
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return attachmentShape(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return attachmentShape(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    private static VoxelShape attachmentShape(Direction facing) {
        return switch (facing) {
            case NORTH -> Block.box(5, 1, 0, 11, 6, 4);
            case SOUTH -> Block.box(5, 1, 12, 11, 6, 16);
            case WEST -> Block.box(0, 1, 5, 4, 6, 11);
            case EAST -> Block.box(12, 1, 5, 16, 6, 11);
            default -> throw new IllegalArgumentException("Faucet facing must be horizontal: " + facing);
        };
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToolFaucetBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.TOOL_FAUCET.get(),
            ToolFaucetBlockEntity::serverTick);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
            BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ToolFaucetBlockEntity faucet) {
            faucet.poweredNeighbourUpdated();
        }
    }
    private void activate(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
            && level.getBlockEntity(pos) instanceof ToolFaucetBlockEntity faucet) faucet.transfer();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        activate(level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(stack, "monkeywrench")
            || org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(stack, "softhammer")) {
            if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, hit.getDirection(), stack)
                && level.getBlockEntity(pos) instanceof ToolFaucetBlockEntity faucet) {
                faucet.configure(player, hand, org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter
                    .supportsAction(stack, "monkeywrench") ? "monkeywrench" : "softhammer");
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.mayUseItemAt(pos, hit.getDirection(), stack)) activate(level, pos, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
