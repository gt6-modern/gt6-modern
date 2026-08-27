// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Indestructible full-cube platform shell for generated spring sources. */
public final class FluidSpringBlock extends BaseEntityBlock {
    public static final MapCodec<FluidSpringBlock> CODEC = simpleCodec(FluidSpringBlock::new);
    public FluidSpringBlock(BlockBehaviour.Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidSpringBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        net.minecraft.world.level.Level level, BlockState state, BlockEntityType<T> type
    ) {
        return !serverAuthority(level.isClientSide) ? null : createTickerHelper(type,
            org.gt6modern.neoforge.registration.Gt6BlockEntities.FLUID_SPRING.get(),
            FluidSpringBlockEntity::serverTick);
    }
    static boolean serverAuthority(boolean clientSide) { return !clientSide; }
}
