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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The primary {@code aName + ".slab.0"} carrier for each colored BlockMetaType family. */
public final class LegacyColoredMaterialSlabBlock extends LegacyColoredMaterialBlock
    implements SimpleWaterloggedBlock {
    private static final java.util.Set<String> PATHS = java.util.Set.of(
        "glass_slab", "glass_glow_slab", "asphalt_slab",
        "cfoam_slab", "concrete_slab", "concrete_reinforced_slab"
    );
    private static final VoxelShape DOWN = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape UP = Block.box(0, 8, 0, 16, 16, 16);
    private static final VoxelShape NORTH = Block.box(0, 0, 0, 16, 16, 8);
    private static final VoxelShape SOUTH = Block.box(0, 0, 8, 16, 16, 16);
    private static final VoxelShape WEST = Block.box(0, 0, 0, 8, 16, 16);
    private static final VoxelShape EAST = Block.box(8, 0, 0, 16, 16, 16);

    private LegacyColoredMaterialSlabBlock(Family family, BlockBehaviour.Properties properties) {
        super(family, properties);
        registerDefaultState(stateDefinition.any().setValue(CatalogColoredBlock.COLOR, 0)
            .setValue(BlockStateProperties.FACING, Direction.DOWN)
            .setValue(BlockStateProperties.WATERLOGGED, false));
    }

    public static boolean handles(String path) {
        return PATHS.contains(path);
    }

    public static LegacyColoredMaterialSlabBlock create(String path) {
        Family family = family(path);
        return new LegacyColoredMaterialSlabBlock(family, properties(family, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CatalogColoredBlock.COLOR, BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var hit = context.getClickLocation();
        var pos = context.getClickedPos();
        Direction clicked = context.getClickedFace();
        Direction side = wrenchSide(clicked, hit.x - pos.getX(), hit.y - pos.getY(), hit.z - pos.getZ());
        if (side == clicked || side == clicked.getOpposite()) side = side.getOpposite();
        return defaultBlockState().setValue(BlockStateProperties.FACING, side)
            .setValue(BlockStateProperties.WATERLOGGED,
                context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit
    ) {
        if (!stack.is(asItem()) || hit.getDirection() != state.getValue(BlockStateProperties.FACING).getOpposite()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int variant = state.getValue(CatalogColoredBlock.COLOR);
        var itemState = stack.get(DataComponents.BLOCK_STATE);
        String requested = itemState == null ? "0" : itemState.properties().getOrDefault("color", "0");
        if (!requested.equals(Integer.toString(variant))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this);
        Block full = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(
            id.getNamespace(), id.getPath().substring(0, id.getPath().length() - "_slab".length())
        ));
        BlockState fullState = full.defaultBlockState().setValue(CatalogColoredBlock.COLOR, variant);
        if (!level.isUnobstructed(fullState, pos, CollisionContext.empty())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!level.setBlock(pos, fullState, Block.UPDATE_ALL)) return ItemInteractionResult.FAIL;
            if (!player.getAbilities().instabuild) stack.shrink(1);
            var sound = fullState.getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Exact source UT.Code1776-1797 edge/corner side selection. */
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

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
            ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(
        BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
        BlockPos pos, BlockPos neighbourPos
    ) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(BlockStateProperties.FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }
}

