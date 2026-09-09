// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Dedicated placed runtime for the first three legacy metal drums. */
public final class BronzeDrumBlock extends BaseEntityBlock {
    public static final MapCodec<BronzeDrumBlock> CODEC = simpleCodec(BronzeDrumBlock::new);
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);
    private final NamespacedId machineId;
    public BronzeDrumBlock(BlockBehaviour.Properties properties) { super(properties); machineId = null; }
    public BronzeDrumBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties); BronzeDrumDefinition.forLegacyId(entry.legacyId()); machineId = entry.id();
    }
    public NamespacedId machineId() { return machineId; }
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
        Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide ? null : (world, pos, blockState, entity) -> {
            if (entity instanceof BronzeDrumBlockEntity drum) drum.serverTick();
        };
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return machineId == null ? null : new BronzeDrumBlockEntity(pos, state); }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity player, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof BronzeDrumBlockEntity drum) drum.loadFromItem(stack);
    }
    @Override public ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
        var stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof BronzeDrumBlockEntity drum) drum.writeToItem(stack);
        return stack;
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var stack = new ItemStack(this);
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof BronzeDrumBlockEntity drum) {
            drum.writeToItem(stack);
        }
        return java.util.List.of(stack);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof BronzeDrumBlockEntity drum) {
            var result = drum.useTool(stack, player, hand);
            if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return result;
        }
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
        return ItemInteractionResult.sidedSuccess(false);
    }
}
