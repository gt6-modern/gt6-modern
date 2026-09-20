// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Placed material-aware Cell or Barrel container. */
public final class CatalogFluidStorageBlock extends BaseEntityBlock {
    private static final net.minecraft.world.phys.shapes.VoxelShape CELL_SHAPE = net.minecraft.world.level.block.Block.box(5, 0, 5, 11, 12, 11);
    public static final MapCodec<CatalogFluidStorageBlock> CODEC = simpleCodec(CatalogFluidStorageBlock::new);
    private final MachineCatalogEntry entry;
    public CatalogFluidStorageBlock(Properties properties) { super(properties); entry = null; }
    public CatalogFluidStorageBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
    }
    public MachineCatalogEntry entry() { return entry; }
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
        net.minecraft.world.level.Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide ? null : (world, pos, blockState, entity) -> {
            if (entity instanceof CatalogFluidStorageBlockEntity storage) storage.serverTick();
        };
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack held,
        BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
        net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (entry != null && entry.legacyClass().equals("MultiTileEntityCell")) {
            return FluidContainerToolInteraction.use(level, pos, held, player, hand);
        }
        return level.getBlockEntity(pos) instanceof CatalogFluidStorageBlockEntity storage ? storage.useTool(held, player, hand)
            : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
        net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return entry != null && entry.legacyClass().equals("MultiTileEntityCell") ? CELL_SHAPE
            : super.getShape(state, level, pos, context);
    }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state,
        net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return getShape(state, level, pos, context);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new CatalogFluidStorageBlockEntity(pos, state);
    }
    @Override public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
        net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof CatalogFluidStorageBlockEntity storage) storage.loadFromItem(stack);
    }
    @Override public net.minecraft.world.item.ItemStack getCloneItemStack(
        net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
        var stack = new net.minecraft.world.item.ItemStack(this);
        if (level.getBlockEntity(pos) instanceof CatalogFluidStorageBlockEntity storage) storage.writeToItem(stack);
        return stack;
    }
    @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
        net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var stack = new net.minecraft.world.item.ItemStack(this);
        var entity = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (entity instanceof CatalogFluidStorageBlockEntity storage) storage.writeToItem(stack);
        return java.util.List.of(stack);
    }
}
