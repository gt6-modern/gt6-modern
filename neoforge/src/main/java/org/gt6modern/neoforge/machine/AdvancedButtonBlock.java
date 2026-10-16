// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Thin, six-facing, no-cover button shell. Inherited horizontal facing is unused. */
public final class AdvancedButtonBlock extends MachineBlock {
    public static final EnumProperty<Direction> BUTTON_FACING = EnumProperty.create("button_facing", Direction.class);
    public static final MapCodec<AdvancedButtonBlock> CODEC = simpleCodec(AdvancedButtonBlock::new);
    private static final String PORTABLE = "gt6modern_advanced_button";
    public AdvancedButtonBlock(Properties properties) { super(properties.noOcclusion().noCollission()); }
    public AdvancedButtonBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties.noOcclusion().noCollission(), entry);
        if (!AdvancedButtonRuntime.handles(entry)) throw new IllegalArgumentException("Not an advanced button");
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder); builder.add(BUTTON_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(BUTTON_FACING, c.getClickedFace());
    }
    private static AdvancedButtonRuntime runtime(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity host ? host.advancedButton() : null;
    }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction query) {
        var r = runtime(level, pos); return r == null ? 0 : r.weakSignal();
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction query) {
        var r = runtime(level, pos); return r == null ? 0 : r.strongSignal(query);
    }
    @Override protected boolean isSignalSource(BlockState state) { return true; }
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }
    @Override protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(BUTTON_FACING)) {
            case DOWN -> Block.box(4, 14, 4, 12, 16, 12);
            case UP -> Block.box(4, 0, 4, 12, 2, 12);
            case NORTH -> Block.box(4, 4, 14, 12, 12, 16);
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 2);
            case WEST -> Block.box(14, 4, 4, 16, 12, 12);
            case EAST -> Block.box(0, 4, 4, 2, 12, 12);
        };
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos,
            BlockState replacement, boolean moving) {
        var r = runtime(level, pos);
        boolean notify = !level.isClientSide && !state.is(replacement.getBlock())
            && r != null && r.weakSignal() > 0;
        // Remove the old BE first, so the ensuing support query cannot see its old signal.
        super.onRemove(state, level, pos, replacement, moving);
        if (notify) {
            level.updateNeighborsAt(pos, this);
            level.updateNeighborsAt(pos.relative(state.getValue(BUTTON_FACING).getOpposite()), this);
            level.updateNeighbourForOutputSignal(pos, this);
        }
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block changed,
            BlockPos changedPos, boolean moving) {
        var r = runtime(level, pos); if (r != null) r.neighborChanged();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        var r = runtime(level, pos);
        if (r == null || r.unreadable() || r.snapshot().lampMode()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!r.canUse(player) || !player.mayUseItemAt(pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
        return r.press() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var r = runtime(level, pos);
        if (r == null || r.unreadable()) return ItemInteractionResult.FAIL;
        String action = null;
        for (String candidate : new String[]{"screwdriver", "cutter", "softhammer", "monkeywrench", "chisel", "magnifyingglass"}) {
            if (ToolItemStateAdapter.supportsAction(stack, candidate)) { action = candidate; break; }
        }
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!r.canUse(player) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) return ItemInteractionResult.FAIL;
        long wear = action.equals("magnifyingglass") ? 1 : action.equals("softhammer") || action.equals("monkeywrench") ? 1000 : 100;
        var prepared = ToolItemStateAdapter.prepareUse(stack, action, wear, level.random);
        if (prepared.isEmpty()) return ItemInteractionResult.FAIL;
        if (!action.equals("magnifyingglass") && !r.tool(action, player.isShiftKeyDown())) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(stack, prepared.get()); player.getInventory().setChanged();
        var current = r.snapshot();
        String mode = current.lampMode() ? "lamp" : current.duration() > 0 ? "button" : "switch";
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.gt6modern.advanced_button.status",
            net.minecraft.network.chat.Component.translatable("message.gt6modern.advanced_button." + mode),
            current.strength(), Math.abs(current.duration()),
            net.minecraft.network.chat.Component.translatable(current.inverted() ? "options.on" : "options.off"),
            net.minecraft.network.chat.Component.translatable(current.glowInverted() ? "options.on" : "options.off"),
            current.designType(), current.designIndex()), true);
        return ItemInteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
            List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.advanced_button.tools"));
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        // Respect the normal loot table/explosion survival result; decorate only actual self drops.
        List<ItemStack> drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity host
                && host.advancedButton() != null) {
            for (ItemStack stack : drops) if (stack.is(asItem())) {
                CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                data.put(PORTABLE, host.advancedButton().portable());
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            }
        }
        return drops;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide || !stack.is(asItem())) return;
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var r = runtime(level, pos);
        if (r != null && data.contains(PORTABLE)) {
            r.load(data.get(PORTABLE));
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity host) host.setChanged();
            level.sendBlockUpdated(pos, state, state, 2);
            level.updateNeighborsAt(pos, this);
        }
    }
}
