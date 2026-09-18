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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Stateless hand-operated mortar; pinned MultiTileEntityMortar.onBlockActivated3. */
public final class MortarBlock extends Block {
    public static final MapCodec<MortarBlock> CODEC = simpleCodec(MortarBlock::new);
    private static final VoxelShape SELECTED_SHAPE = box(2, 0, 2, 14, 6, 14);
    private static final VoxelShape COLLISION_SHAPE = Shapes.or(
        box(12, 0, 2, 14, 6, 14),
        box(2, 0, 12, 14, 6, 14),
        box(2, 0, 2, 4, 6, 14),
        box(2, 0, 2, 14, 6, 4),
        box(2, 0, 2, 14, 1, 14)
    );

    public MortarBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
        CollisionContext context) {
        return SELECTED_SHAPE;
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
        CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // The legacy handler consumes even unmatched clicks; allowing fallback would place the input.
        if (!level.isClientSide && !player.isSpectator() && !(player instanceof FakePlayer)
            && player.mayUseItemAt(pos, hit.getDirection(), stack) && level.mayInteract(player, pos)
            && !recipeCorner(pos, hit)) {
            ToolRecipeTransaction.mortar(level, pos, player, hand);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean recipeCorner(BlockPos pos, BlockHitResult hit) {
        return hit.getDirection() == Direction.UP
            && hit.getLocation().x - pos.getX() <= 0.25
            && hit.getLocation().z - pos.getZ() <= 0.25;
    }
}
