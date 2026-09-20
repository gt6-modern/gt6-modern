// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ToolGrindstoneBlock extends BaseEntityBlock {
    public static final MapCodec<ToolGrindstoneBlock> CODEC = simpleCodec(ToolGrindstoneBlock::new);
    public ToolGrindstoneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return Block.box(2, 0, 2, 14, 15, 14);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return Block.box(2, 0, 2, 14, 15, 14);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToolGrindstoneBlockEntity(pos, state);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (hit.getDirection() != facing && hit.getDirection() != Direction.UP) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        double x = hit.getLocation().x - pos.getX(), z = hit.getLocation().z - pos.getZ();
        boolean recipeView = hit.getDirection() == Direction.UP
            && x <= (facing.getAxis() == Direction.Axis.Z ? .5 : .25)
            && z <= (facing.getAxis() == Direction.Axis.X ? .5 : .25);
        if (!recipeView && !level.isClientSide && !player.isSpectator()
            && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer)
            && level.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), stack)
            && level.getBlockEntity(pos) instanceof ToolGrindstoneBlockEntity grindstone) {
            grindstone.interact(player, hand);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
