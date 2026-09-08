// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Original PLACEABLE 32736, facing toward the supporting tree-hole face. */
public final class SapBagBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FULL =
        net.minecraft.world.level.block.state.properties.BooleanProperty.create("full");
    public static final MapCodec<SapBagBlock> CODEC = simpleCodec(SapBagBlock::new);
    public SapBagBlock(BlockBehaviour.Properties properties) {
        super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(FULL, false));
    }
    public static Block registered() { return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/placeable/32736")).get(); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, FULL); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return context.getClickedFace().getAxis().isHorizontal()
            ? defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite()) : null;
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(5, 0, 0, 11, 7, 6);
            case SOUTH -> Block.box(5, 0, 10, 11, 7, 16);
            case WEST -> Block.box(0, 0, 5, 6, 7, 11);
            default -> Block.box(10, 0, 5, 16, 7, 11);
        };
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SapBagBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.SAP_BAG.get(), SapBagBlockEntity::serverTick);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        collect(level, pos, player, hand, hit); return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        collect(level, pos, player, InteractionHand.MAIN_HAND, hit); return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static void collect(Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide || !player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, hit.getDirection(), held)
                || !(level.getBlockEntity(pos) instanceof SapBagBlockEntity bag)) return;
        ItemStack resin = bag.takeResin();
        if (!resin.isEmpty()) { player.addItem(resin); if (!resin.isEmpty()) Block.popResource(level, pos, resin); return; }
        if (held.getCount() != 1 || bag.fluid().isEmpty()) return;
        var handler = FluidUtil.getFluidHandler(held.copy()).orElse(null);
        if (handler == null) return;
        int accepted = handler.fill(bag.fluid(), IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0 || handler.fill(bag.fluid().copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE) != accepted) return;
        if (bag.drain(accepted)) player.setItemInHand(hand, handler.getContainer());
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof SapBagBlockEntity bag) {
            Block.popResource(level, pos, bag.takeResin()); // Legacy breaking a bag discards its liquid, but not stored resin.
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
