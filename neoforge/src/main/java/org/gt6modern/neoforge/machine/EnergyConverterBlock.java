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
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * P12-E06 S4: dedicated host block for the packet-to-packet energy converters
 * (legacy {@code TileEntityBase10EnergyConverter} family). FRONT emits the
 * converted family, every other side accepts the input family.
 */
public final class EnergyConverterBlock extends BaseEntityBlock {
    public static final MapCodec<EnergyConverterBlock> CODEC = simpleCodec(properties -> new EnergyConverterBlock(properties, null));
    private final MachineCatalogEntry entry;

    public EnergyConverterBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public EnergyConverterBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    protected ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state,
        Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult coverResult = SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (coverResult != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return coverResult;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        net.minecraft.world.InteractionResult coverResult =
            SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (coverResult != net.minecraft.world.InteractionResult.PASS) {
            return coverResult;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        Direction direction) {
        if (level instanceof Level actualLevel
            && actualLevel.getBlockEntity(pos) instanceof CoveredEnergyBlockEntity host
            && host.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.weakSignal(actualLevel, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        return super.getSignal(state, level, pos, direction);
    }

    @Override
    protected int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level,
        BlockPos pos, Direction direction) {
        if (level instanceof Level actualLevel
            && actualLevel.getBlockEntity(pos) instanceof CoveredEnergyBlockEntity host
            && host.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.strongSignal(actualLevel, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        return super.getDirectSignal(state, level, pos, direction);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return entry != null || super.isSignalSource(state);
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
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
        BlockPos fromPos, boolean isMoving) {
        // A neighbouring signal change can alter an installed Redstone Machine Switch
        // command; reapply it immediately on the server.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity converter) {
            converter.refreshMachineControl();
        }
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new EnergyConverterBlockEntity(pos, state);
    }

    /**
     * Installed-cover conservation: converter hosts have no inventory drops of
     * their own, so removal must return each installed attachment exactly once.
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && !level.isClientSide
            && level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity converter) {
            SideAttachmentInteractions.dropCovers(level, pos, converter.attachments());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.ENERGY_CONVERTER.get(),
            EnergyConverterBlockEntity::serverTick);
    }
}
