// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative no-GUI interaction shell shared by the bowl and its table variant. */
public final class ToolMixingBowlBlock extends BaseEntityBlock {
    public static final MapCodec<ToolMixingBowlBlock> CODEC = simpleCodec(ToolMixingBowlBlock::new);
    private static final VoxelShape BOWL_COLLISION = Shapes.or(
        Block.box(14, 0, 0, 16, 8, 16), Block.box(0, 0, 14, 16, 8, 16),
        Block.box(0, 0, 0, 2, 8, 16), Block.box(0, 0, 0, 16, 8, 2),
        Block.box(0, 0, 0, 16, 2, 16));
    private static final VoxelShape TABLE_COLLISION = Shapes.or(
        Block.box(14, 8, 0, 16, 16, 16), Block.box(0, 8, 14, 16, 16, 16),
        Block.box(0, 8, 0, 2, 16, 16), Block.box(0, 8, 0, 16, 16, 2),
        Block.box(0, 0, 0, 16, 10, 16));
    private final MachineCatalogEntry entry;

    public ToolMixingBowlBlock(Properties properties) { this(properties, null); }
    public ToolMixingBowlBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
    }
    private boolean table() {
        return entry != null && entry.legacyClass().equals("MultiTileEntityMixingBowlTable");
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return table() ? Shapes.block() : Block.box(0, 0, 0, 16, 8, 16);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return table() ? TABLE_COLLISION : BOWL_COLLISION;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToolMixingBowlBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.TOOL_MIXING_BOWL.get(), ToolMixingBowlBlockEntity::serverTick);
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
        if (level.isClientSide || player.isSpectator() || !level.mayInteract(player, pos)
            || player instanceof net.neoforged.neoforge.common.util.FakePlayer
            || !player.mayUseItemAt(pos, hit.getDirection(), player.getItemInHand(hand))) return;
        double localX = hit.getLocation().x - pos.getX();
        double localZ = hit.getLocation().z - pos.getZ();
        if (hit.getDirection() == net.minecraft.core.Direction.UP && localX <= .125 && localZ <= .125) return;
        if (!(level.getBlockEntity(pos) instanceof ToolMixingBowlBlockEntity bowl)) return;
        boolean itemFirst = hit.getDirection() == net.minecraft.core.Direction.UP
            && localX > .125 && localX < .875 && localZ > .125 && localZ < .875;
        if (bowl.interact(player, hand, hit.getDirection())) return;
        ItemStack held = player.getItemInHand(hand);
        boolean filledContainer = net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(held.copyWithCount(1))
            .map(handler -> !handler.drain(Integer.MAX_VALUE,
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty()).orElse(false);
        if (filledContainer && net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(
                player, hand, bowl.handFluidHandler())) return;
        if (itemFirst && bowl.insertHeld(player, hand)) return;
        if (net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(
                player, hand, bowl.handFluidHandler())) return;
        if (!itemFirst && bowl.insertHeld(player, hand)) return;
        bowl.collectInputs(player);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide
            && level.getBlockEntity(pos) instanceof ToolMixingBowlBlockEntity bowl) bowl.dropContents();
        super.onRemove(state, level, pos, next, moving);
    }
}
