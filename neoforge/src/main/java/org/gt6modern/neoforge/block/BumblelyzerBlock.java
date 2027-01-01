// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * Modern equivalent of the legacy Bumblelyzer machine body (pinned legacy
 * {@code 3703e403}, MTE 20541-20545): the five voltage tiers share one body shape and
 * one block entity type; the tier only scales the accepted EU packet size
 * (32/128/512/2048/8192 units per tick, legacy {@code NBT_INPUT}).
 */
public final class BumblelyzerBlock extends BaseEntityBlock {
    public static final MapCodec<BumblelyzerBlock> CODEC = simpleCodec(
        properties -> new BumblelyzerBlock(properties, 1));
    public static final EnumProperty<BumblelyzerVisualState> VISUAL_STATE =
        EnumProperty.create("machine_state", BumblelyzerVisualState.class);

    private final int tier;

    public BumblelyzerBlock(Properties properties, int tier) {
        super(properties);
        if (tier < 1 || tier > 5) {
            throw new IllegalArgumentException("Bumblelyzer tier must be 1..5: " + tier);
        }
        this.tier = tier;
        // D187: the body art is directional (distinct front/back/left/right sprites) and the
        // legacy rows declare side-specific IO, so the block carries a horizontal facing.
        registerDefaultState(stateDefinition.any()
            .setValue(HorizontalDirectionalBlock.FACING, HorizontalMachineFacing.DEFAULT_FACING)
            .setValue(VISUAL_STATE, BumblelyzerVisualState.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        HorizontalMachineFacing.defineFacing(builder);
        builder.add(VISUAL_STATE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
            HorizontalDirectionalBlock.FACING, HorizontalMachineFacing.facingFor(context))
            .setValue(VISUAL_STATE, BumblelyzerVisualState.IDLE);
    }

    /** 1..5, mirroring the legacy Electric_T voltage tiers (NBT_INPUT 32..8192). */
    public int tier() {
        return tier;
    }

    /** Legacy basic-machine hardness/resistance (NBT_HARDNESS 4.0 / NBT_RESISTANCE 4.0). */
    public static Properties buildProperties() {
        return Properties.of()
            .strength(4.0F, 4.0F)
            .sound(net.minecraft.world.level.block.SoundType.METAL);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BumblelyzerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, Gt6BlockEntities.BUMBLELYZER.get(),
            BumblelyzerBlockEntity::serverTick);
    }

    /** Basic machines open their GUI from every side (legacy onBlockActivated). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BumblelyzerBlockEntity be
            && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(be, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Legacy machine break: contained items drop with the body. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state,
        Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BumblelyzerBlockEntity be) {
            for (ItemStack stack : be.breakContents()) {
                Block.popResource(level, pos, stack);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
