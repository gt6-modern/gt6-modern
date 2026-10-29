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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Dedicated six-facing host for the eight source liquid motors. */
public final class LiquidMotorBlock extends CoveredEnergyBlock {
    public static final MapCodec<LiquidMotorBlock> CODEC = simpleCodec(properties -> new LiquidMotorBlock(properties, null));
    private final MachineCatalogEntry entry;

    public LiquidMotorBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public LiquidMotorBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    protected MapCodec<? extends CoveredEnergyBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, MachineBlock.VISUAL_STATE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new LiquidMotorBlockEntity(pos, state);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
        boolean willHarvest, net.minecraft.world.level.material.FluidState fluid) {
        if (level.getBlockEntity(pos) instanceof LiquidMotorBlockEntity host && host.hasUnreadableState()) return false;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.LIQUID_MOTOR.get(),
            LiquidMotorBlockEntity::serverTick);
    }
    @Override protected CoveredEnergyBlockEntity coverHost(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LiquidMotorBlockEntity host ? host : null;
    }
    @Override protected boolean allowsInteraction(Level level, BlockPos pos) {
        return !(coverHost(level, pos) instanceof LiquidMotorBlockEntity host) || !host.hasUnreadableState();
    }
    @Override protected ItemInteractionResult useHostTool(net.minecraft.world.item.ItemStack stack, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return coverHost(level, pos) instanceof LiquidMotorBlockEntity host
            ? host.useTool(stack, player, hand, hit) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
