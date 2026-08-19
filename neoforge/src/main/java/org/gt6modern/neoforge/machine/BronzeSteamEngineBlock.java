// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.network.PacketDistributor;
import org.gt6modern.neoforge.network.ToggleSteamEnginePayload;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Static directional world shell for the selected Bronze Steam Engine. */
public final class BronzeSteamEngineBlock extends BaseEntityBlock {
    public static final MapCodec<BronzeSteamEngineBlock> CODEC =
        simpleCodec(BronzeSteamEngineBlock::new);
    public static final EnumProperty<SteamEngineVisualState> VISUAL_STATE =
        EnumProperty.create("machine_state", SteamEngineVisualState.class);

    public BronzeSteamEngineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(
            stateDefinition.any()
                .setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(VISUAL_STATE, SteamEngineVisualState.READY)
        );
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
            HorizontalDirectionalBlock.FACING,
            context.getHorizontalDirection().getOpposite()
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING, VISUAL_STATE);
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult
    ) {
        if (FluidUtil.interactWithFluidHandler(
            player,
            hand,
            level,
            pos,
            hitResult.getDirection()
        )) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(Gt6Items.STEAM_BUCKET.get()) && !level.isClientSide) {
            player.displayClientMessage(
                Component.translatable(failedSteamInteractionKey(state, hitResult)),
                true
            );
        }

        // A held item must never fall through to the empty-hand control payload.
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    static String failedSteamInteractionKey(BlockState state, BlockHitResult hitResult) {
        return hitResult.getDirection() == state
            .getValue(HorizontalDirectionalBlock.FACING)
            .getOpposite()
            ? "message.gt6modern.steam_engine.cannot_accept_steam"
            : "message.gt6modern.steam_engine.rear_input_only";
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hitResult
    ) {
        if (level.isClientSide) {
            PacketDistributor.sendToServer(new ToggleSteamEnginePayload(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BronzeSteamEngineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level,
        BlockState state,
        BlockEntityType<T> type
    ) {
        return level.isClientSide
            ? null
            : createTickerHelper(
                type,
                Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(),
                BronzeSteamEngineBlockEntity::serverTick
            );
    }
}
