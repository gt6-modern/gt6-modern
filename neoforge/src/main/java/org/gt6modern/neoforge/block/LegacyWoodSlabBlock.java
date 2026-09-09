// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/** Canonical source slab identity with six occupied half-spaces. */
public class LegacyWoodSlabBlock extends LegacyWoodPaletteBlock implements SimpleWaterloggedBlock {
    private static final VoxelShape DOWN = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape UP = Block.box(0, 8, 0, 16, 16, 16);
    private static final VoxelShape NORTH = Block.box(0, 0, 0, 16, 16, 8);
    private static final VoxelShape SOUTH = Block.box(0, 0, 8, 16, 16, 16);
    private static final VoxelShape WEST = Block.box(0, 0, 0, 8, 16, 16);
    private static final VoxelShape EAST = Block.box(8, 0, 0, 16, 16, 16);

    protected LegacyWoodSlabBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.DOWN)
            .setValue(BlockStateProperties.WATERLOGGED, false));
    }
    static LegacyWoodSlabBlock createSlab(boolean singlePalette, BlockBehaviour.Properties properties) {
        return singlePalette ? new SinglePaletteSlab(properties) : new LegacyWoodSlabBlock(properties);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT, BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var hit = context.getClickLocation();
        var pos = context.getClickedPos();
        Direction clicked = context.getClickedFace();
        Direction side = wrenchSide(clicked, hit.x - pos.getX(), hit.y - pos.getY(), hit.z - pos.getZ());
        // ItemBlockMetaType:44-46 flips only the normal or opposite selected side.
        if (side == clicked || side == clicked.getOpposite()) side = side.getOpposite();
        return defaultBlockState().setValue(BlockStateProperties.FACING, side)
            .setValue(BlockStateProperties.WATERLOGGED,
                context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem()) || hit.getDirection() != state.getValue(BlockStateProperties.FACING).getOpposite()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int variant = state.hasProperty(VARIANT) ? state.getValue(VARIANT) : 0;
        var properties = stack.get(DataComponents.BLOCK_STATE);
        String requested = properties == null ? "0" : properties.properties().getOrDefault("variant", "0");
        if (!requested.equals(Integer.toString(variant))) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var id = BuiltInRegistries.BLOCK.getKey(this);
        var full = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
            id.getPath().substring(0, id.getPath().length() - "_slab".length())));
        var fullState = full.defaultBlockState();
        if (fullState.hasProperty(VARIANT)) fullState = fullState.setValue(VARIANT, variant);
        if (!level.isUnobstructed(fullState, pos, CollisionContext.empty())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!level.setBlock(pos, fullState, 3)) return ItemInteractionResult.FAIL;
            if (!player.getAbilities().instabuild) stack.shrink(1);
            var sound = fullState.getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Exact UT.Code1776-1797 edge/corner selection; no player-look heuristic. */
    private static Direction wrenchSide(Direction face, double x, double y, double z) {
        return switch (face.getAxis()) {
            case Y -> {
                if (x < .25) yield z < .25 || z > .75 ? face.getOpposite() : Direction.WEST;
                if (x > .75) yield z < .25 || z > .75 ? face.getOpposite() : Direction.EAST;
                if (z < .25) yield Direction.NORTH;
                if (z > .75) yield Direction.SOUTH;
                yield face;
            }
            case Z -> {
                if (x < .25) yield y < .25 || y > .75 ? face.getOpposite() : Direction.WEST;
                if (x > .75) yield y < .25 || y > .75 ? face.getOpposite() : Direction.EAST;
                if (y < .25) yield Direction.DOWN;
                if (y > .75) yield Direction.UP;
                yield face;
            }
            case X -> {
                if (z < .25) yield y < .25 || y > .75 ? face.getOpposite() : Direction.NORTH;
                if (z > .75) yield y < .25 || y > .75 ? face.getOpposite() : Direction.SOUTH;
                if (y < .25) yield Direction.DOWN;
                if (y > .75) yield Direction.UP;
                yield face;
            }
        };
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour,
                                               LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(BlockStateProperties.FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }
    private static final class SinglePaletteSlab extends LegacyWoodSlabBlock {
        private SinglePaletteSlab(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
        }
    }
}
