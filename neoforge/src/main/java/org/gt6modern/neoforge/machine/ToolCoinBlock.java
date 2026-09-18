// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Dedicated state owner for existing placeable/32700, consumed by coinage. */
public final class ToolCoinBlock extends BaseEntityBlock {
    public static final MapCodec<ToolCoinBlock> CODEC = simpleCodec(ToolCoinBlock::new);
    public ToolCoinBlock(BlockBehaviour.Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ToolCoinBlockEntity(pos, state); }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof ToolCoinBlockEntity coin ? coin.coinItem(1) : ItemStack.EMPTY;
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state,
        net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        return builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
            instanceof ToolCoinBlockEntity coin ? coin.coinDrops() : java.util.List.of();
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,
        net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
        net.minecraft.world.phys.BlockHitResult hit) {
        interact(level, pos, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state,
        net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
        net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        interact(level, pos, player, hand, hit);
        // The old coin always consumes interaction, including mismatched engravings.
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    private void interact(net.minecraft.world.level.Level level, BlockPos pos,
        net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
        net.minecraft.world.phys.BlockHitResult hit) {
        if (!level.isClientSide && hit.getDirection() == net.minecraft.core.Direction.UP
            && !player.isSpectator() && level.mayInteract(player, pos)
            && player.mayUseItemAt(pos, hit.getDirection(), player.getItemInHand(hand))
            && level.getBlockEntity(pos) instanceof ToolCoinBlockEntity coin) {
            coin.interact(player, hand, hit.getLocation());
        }
    }
}
