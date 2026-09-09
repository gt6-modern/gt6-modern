// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.worldgen.BushGrowthState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Existing {@code gt6modern:bush} identity with legacy maturity and picking. */
public final class BushBlock extends BaseEntityBlock {
    public static final MapCodec<BushBlock> CODEC = simpleCodec(BushBlock::new);
    public static final IntegerProperty AGE = IntegerProperty.create(
        "age", BushGrowthState.MIN_STAGE, BushGrowthState.MATURE_STAGE
    );
    public static final BooleanProperty ATTACHED = BooleanProperty.create("attached");
    /** For a side bush, points to its core, matching the legacy mFacing. */
    public static final DirectionProperty FACING = DirectionProperty.create("facing");
    public static final EnumProperty<BushBerry> BERRY = EnumProperty.create("berry", BushBerry.class);

    public BushBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, BushGrowthState.MIN_STAGE)
            .setValue(ATTACHED, false).setValue(FACING, Direction.DOWN).setValue(BERRY, BushBerry.STRING));
    }

    /** The stage used by legacy world generation: immediately harvestable. */
    public BlockState matureState() {
        return defaultBlockState().setValue(AGE, BushGrowthState.MATURE_STAGE);
    }

    public BlockState attachedState(Direction towardCore, int age) {
        return defaultBlockState().setValue(ATTACHED, true).setValue(FACING, towardCore)
            .setValue(AGE, age);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BushBerry berry = BushBerry.EMPTY;
        var data = context.getItemInHand().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        // Legacy modern drops had only the berry string; absent schema remains readable.
        if (data.contains("gt6modern_bush_schema")
                && (!data.contains("gt6modern_bush_schema", net.minecraft.nbt.Tag.TAG_INT)
                    || data.getInt("gt6modern_bush_schema") != 1
                    || !data.contains("gt6modern_bush_berry", net.minecraft.nbt.Tag.TAG_STRING))) return null;
        if (data.contains("gt6modern_bush_berry")) {
            try { berry = BushBerry.valueOf(data.getString("gt6modern_bush_berry").toUpperCase(java.util.Locale.ROOT)); }
            catch (IllegalArgumentException exception) { return null; }
        }
        Direction towardCore = context.getClickedFace().getOpposite();
        BlockState parent = context.getLevel().getBlockState(
            context.getClickedPos().relative(towardCore));
        if (parent.is(this) && !parent.getValue(ATTACHED)
                && (berry == BushBerry.EMPTY || parent.getValue(BERRY) == berry)) {
            return attachedState(towardCore, BushGrowthState.MIN_STAGE).setValue(BERRY, parent.getValue(BERRY));
        }
        BlockState soil = context.getLevel().getBlockState(context.getClickedPos().below());
        return soil.is(Blocks.DIRT) || soil.is(Blocks.GRASS_BLOCK) || soil.is(Blocks.FARMLAND)
            ? defaultBlockState().setValue(BERRY, berry) : null;
    }

    @Override protected java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        if (state.getValue(BERRY) != BushBerry.EMPTY) {
            var data = new CompoundTag(); data.putString("gt6modern_bush_berry", state.getValue(BERRY).getSerializedName());
            data.putInt("gt6modern_bush_schema", 1);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
        return java.util.List.of(stack);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return bushShape(state, 4);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return bushShape(state, 2);
    }

    private static VoxelShape bushShape(BlockState state, int thickness) {
        if (!state.getValue(ATTACHED)) return Block.box(0, 0, 0, 16, 16, 16);
        return switch (state.getValue(FACING)) {
            case WEST -> Block.box(0, 2, 2, thickness, 14, 14);
            case EAST -> Block.box(16 - thickness, 2, 2, 16, 14, 14);
            case DOWN -> Block.box(2, 0, 2, 14, thickness, 14);
            case UP -> Block.box(2, 16 - thickness, 2, 14, 16, 14);
            case NORTH -> Block.box(2, 2, 0, 14, 14, thickness);
            case SOUTH -> Block.box(2, 2, 16 - thickness, 14, 14, 16);
        };
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos,
            Block changedBlock, BlockPos changedPos, boolean moving) {
        if (!level.isClientSide && state.getValue(ATTACHED)) {
            BlockPos parentPos = pos.relative(state.getValue(FACING));
            if (!level.hasChunkAt(parentPos)) return;
            BlockState parent = level.getBlockState(parentPos);
            if (!parent.is(this) || parent.getValue(ATTACHED)) {
                level.destroyBlock(pos, true);
            }
        }
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, ATTACHED, FACING, BERRY);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BushBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type
    ) {
        return !serverAuthority(level.isClientSide) ? null : createTickerHelper(
            type, Gt6BlockEntities.BUSH.get(), BushBlockEntity::serverTick
        );
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hitResult
    ) {
        if (state.getValue(BERRY) == BushBerry.EMPTY) {
            BushBerry selected = BushBerry.fromItem(stack);
            if (selected != BushBerry.EMPTY && !level.isClientSide && player.mayBuild()
                    && level.mayInteract(player, pos) && player.mayUseItemAt(pos, hitResult.getDirection(), stack)) {
                level.setBlock(pos, state.setValue(BERRY, selected), Block.UPDATE_ALL);
                return ItemInteractionResult.SUCCESS;
            }
        }
        if (!isMature(state)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            harvest(level, pos, state, player, hitResult);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hitResult
    ) {
        if (!isMature(state)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            harvest(level, pos, state, player, hitResult);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void harvest(
        Level level, BlockPos pos, BlockState state,
        Player player, BlockHitResult hitResult
    ) {
        if (!player.mayBuild() || !level.mayInteract(player, pos)
                || state.getValue(BERRY) == BushBerry.EMPTY
                || !(level.getBlockEntity(pos) instanceof BushBlockEntity bush)) {
            return;
        }
        BushGrowthState.HarvestResult result = bush.harvest(
            state,
            () -> level.random.nextInt(2),
            resetState -> level.setBlock(pos, resetState, Block.UPDATE_CLIENTS)
        );
        if (!result.harvested()) {
            return;
        }

        ItemStack berries = state.getValue(BERRY).stack(result.berryCount());
        player.addItem(berries);
        if (!berries.isEmpty()) {
            Block.popResource(level, pos.relative(hitResult.getDirection()), berries);
        }
    }

    static boolean isMature(BlockState state) {
        return state.getValue(AGE) == BushGrowthState.MATURE_STAGE;
    }

    static boolean serverAuthority(boolean clientSide) {
        return !clientSide;
    }
}
