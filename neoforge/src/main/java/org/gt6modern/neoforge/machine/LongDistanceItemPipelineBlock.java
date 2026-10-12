// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

public final class LongDistanceItemPipelineBlock extends BaseEntityBlock {
    public static final MapCodec<LongDistanceItemPipelineBlock> CODEC = simpleCodec(LongDistanceItemPipelineBlock::new);
    public LongDistanceItemPipelineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.UP));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LongDistanceItemPipelineBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.LONG_DISTANCE_ITEM_PIPELINE.get(),
            LongDistanceItemPipelineBlockEntity::serverTick);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && (!ItemPipelineToolInteraction.mayUse(level, pos, player, held, hit)
                || player.getItemInHand(hand) != held)) return ItemInteractionResult.FAIL;
        ItemInteractionResult cover = SideAttachmentInteractions.useItemOn(held, level, pos, player, hit);
        if (cover != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return cover;
        return ItemPipelineToolInteraction.use(level, pos, player, hand, held, hit);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && !ItemPipelineToolInteraction.mayUse(level, pos, player, ItemStack.EMPTY, hit)) return InteractionResult.FAIL;
        return SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.UP : player.getXRot() >= 65 ? Direction.UP
            : player.getXRot() <= -65 ? Direction.DOWN : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof LongDistanceItemPipelineBlockEntity endpoint)) return;
        try { ItemPipelineState.readPortable(stack, asItem()).ifPresent(endpoint::loadPortableCovers); }
        catch (IllegalArgumentException ignored) { /* BlockItem preflight rejects before placement. */ }
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof LongDistanceItemPipelineBlockEntity endpoint) {
            return ItemPipelineState.decorateDrops(drops, asItem(), endpoint.attachments());
        }
        return drops;
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LongDistanceItemPipelineBlockEntity endpoint) endpoint.refreshMachineControl();
        super.neighborChanged(state, level, pos, block, fromPos, moving);
    }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return SideAttachmentInteractions.weakSignal(level, pos, side);
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return SideAttachmentInteractions.strongSignal(level, pos, side);
    }
    @Override protected boolean isSignalSource(BlockState state) { return true; }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        LongDistanceItemPipelines.changed(level, pos);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        // Covers travel on the block's one portable drop. Never enumerate the remote proxy slots.
        if (!state.is(replacement.getBlock())) LongDistanceItemPipelines.removed(level, pos);
        super.onRemove(state, level, pos, replacement, moved);
    }
}
