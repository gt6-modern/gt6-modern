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
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * P12-E06 S5: dedicated host block for the legacy single-block passive battery
 * catalog identities (BatteryEU/AdvEU/LU rows and the Power Cells). The block
 * carries FACING like the other dedicated machine hosts: it marks the modern
 * push-dispatch face, while reception itself stays side-agnostic as in legacy.
 */
public final class PassiveBatteryBlock extends BaseEntityBlock {
    public static final MapCodec<PassiveBatteryBlock> CODEC = simpleCodec(properties -> new PassiveBatteryBlock(properties, null));
    private final MachineCatalogEntry entry;

    public PassiveBatteryBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public PassiveBatteryBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    public MachineCatalogEntry entry() {
        return entry;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new PassiveBatteryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.PASSIVE_BATTERY.get(),
            PassiveBatteryBlockEntity::serverTick);
    }
}
