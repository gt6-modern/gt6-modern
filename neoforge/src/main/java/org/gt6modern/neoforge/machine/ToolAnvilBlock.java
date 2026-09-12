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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;

public final class ToolAnvilBlock extends BaseEntityBlock {
    public static final MapCodec<ToolAnvilBlock> CODEC = simpleCodec(ToolAnvilBlock::new);
    private final MachineCatalogEntry entry;

    public ToolAnvilBlock(BlockBehaviour.Properties properties) { this(properties, null); }
    public ToolAnvilBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }
    public MachineCatalogEntry entry() { return entry; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new ToolAnvilBlockEntity(pos, state);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        interact(level, pos, player, hand, hit);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        interact(level, pos, player, InteractionHand.MAIN_HAND, hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static void interact(Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
            && player.mayUseItemAt(pos, hit.getDirection(), player.getItemInHand(hand))
            && level.getBlockEntity(pos) instanceof ToolAnvilBlockEntity anvil) {
            anvil.interact(player, hand, hit);
        }
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide
            && level.getBlockEntity(pos) instanceof ToolAnvilBlockEntity anvil) {
            anvil.dropContents();
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
