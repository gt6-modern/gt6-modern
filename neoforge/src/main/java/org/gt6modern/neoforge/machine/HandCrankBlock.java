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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Player-interaction server control (held or empty hand) and sided redstone shell for legacy 32111. */
public final class HandCrankBlock extends BaseEntityBlock {
    public static final MapCodec<HandCrankBlock> CODEC = simpleCodec(HandCrankBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private final NamespacedId machineId;

    public HandCrankBlock(BlockBehaviour.Properties properties) {
        super(properties);
        machineId = null;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public HandCrankBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        machineId = entry.id();
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public NamespacedId machineId() { return machineId; }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, placementFacing(context.getClickedFace()));
    }

    static Direction placementFacing(Direction clickedFace) {
        return clickedFace.getOpposite();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return machineId == null ? null : new HandCrankBlockEntity(pos, state);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Legacy onBlockActivated3 returns true for both held and empty hands.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HandCrankBlockEntity crank) {
            crank.activate(player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HandCrankBlockEntity crank) {
            crank.activate(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public boolean isSignalSource(BlockState state) { return true; }
    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return signal(state, level, pos, side);
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return signal(state, level, pos, side);
    }
    private static int signal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (side != state.getValue(FACING).getOpposite()) return 0;
        return level.getBlockEntity(pos) instanceof HandCrankBlockEntity crank && crank.active() ? 15 : 0;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.HAND_CRANK.get(), HandCrankBlockEntity::serverTick);
    }
}
