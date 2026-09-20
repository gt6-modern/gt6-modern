// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

/** Dedicated source Juicer block with a hollow output vessel and hand-only processing. */
public final class ToolJuicerBlock extends BaseEntityBlock {
    public static final MapCodec<ToolJuicerBlock> CODEC = simpleCodec(ToolJuicerBlock::new);
    private static final VoxelShape SELECTION = Block.box(2, 0, 2, 14, 4, 14);
    private static final VoxelShape COLLISION = Shapes.or(
        Block.box(2, 0, 2, 14, 1, 14), Block.box(2, 0, 2, 4, 4, 14),
        Block.box(12, 0, 2, 14, 4, 14), Block.box(4, 0, 2, 12, 4, 4),
        Block.box(4, 0, 12, 12, 4, 14));
    public ToolJuicerBlock(BlockBehaviour.Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ToolJuicerBlockEntity(pos, state); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) { return SELECTION; }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) { return COLLISION; }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, net.minecraft.world.level.Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return interact(level, pos, player, hand, hit) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
            : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level,
            BlockPos pos, Player player, BlockHitResult hit) {
        return interact(level, pos, player, InteractionHand.MAIN_HAND, hit)
            ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }
    private static boolean interact(net.minecraft.world.level.Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator() || level.isClientSide || !level.mayInteract(player, pos)
            || player instanceof net.neoforged.neoforge.common.util.FakePlayer
            || !player.mayUseItemAt(pos, hit.getDirection(), player.getItemInHand(hand))) return false;
        double x = hit.getLocation().x - pos.getX();
        double z = hit.getLocation().z - pos.getZ();
        if (hit.getDirection() == net.minecraft.core.Direction.UP && x <= .25 && z <= .25) return true;
        if (!(level.getBlockEntity(pos) instanceof ToolJuicerBlockEntity juicer)) return false;
        if (juicer.interact(player, hand)) return true;
        return net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(
            player, hand, level, pos, hit.getDirection());
    }
}
