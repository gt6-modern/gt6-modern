// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** The source table has a crafting top and a separate axial storage face. */
public final class ToolCraftingTableBlock extends BaseEntityBlock {
    public static final MapCodec<ToolCraftingTableBlock> CODEC = simpleCodec(ToolCraftingTableBlock::new);
    private final MachineCatalogEntry entry;
    public ToolCraftingTableBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }
    public ToolCraftingTableBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }
    boolean charging() {
        return entry != null && entry.legacyClass().equals("MultiTileEntityChargingCraftingTable");
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            context.getHorizontalDirection().getOpposite());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToolCraftingTableBlockEntity(pos, state);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        boolean storage = hit.getDirection().getAxis() == state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
        if (hit.getDirection() != Direction.UP && !storage) return InteractionResult.PASS;
        if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
            && level.getBlockEntity(pos) instanceof ToolCraftingTableBlockEntity table) {
            player.openMenu(table.menuProvider(storage));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        String action = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(stack, "monkeywrench")
            ? "monkeywrench" : org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(stack, "screwdriver")
                ? "screwdriver" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
            && player.mayUseItemAt(pos, hit.getDirection(), stack)
            && level.getBlockEntity(pos) instanceof ToolCraftingTableBlockEntity table) {
            table.configure(player, hand, hit.getDirection(), action);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof ToolCraftingTableBlockEntity table) {
            table.dropContents();
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
