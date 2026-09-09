// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Dedicated small, non-solid placed form of legacy Ceramic Jug 32740. */
public final class CeramicJugBlock extends BaseEntityBlock {
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
        Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type
    ) {
        return level.isClientSide ? null : FluidContainerRain::tick;
    }
    public static final MapCodec<CeramicJugBlock> CODEC = simpleCodec(CeramicJugBlock::new);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 14, 13);
    private final NamespacedId machineId;

    public CeramicJugBlock(BlockBehaviour.Properties properties) {
        super(properties);
        machineId = null;
    }

    public CeramicJugBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        if (entry.legacyId() != 32740) {
            throw new IllegalArgumentException("Not ceramic jug 32740");
        }
        machineId = entry.id();
    }

    public NamespacedId machineId() { return machineId; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return machineId == null ? null : new CeramicJugBlockEntity(pos, state);
    }

    @Override protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit
    ) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var tool = FluidContainerToolInteraction.use(level, pos, stack, player, hand);
        if (tool != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return tool;
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
        return ItemInteractionResult.sidedSuccess(false);
    }

    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level,
        BlockPos pos, Player player, BlockHitResult hit) {
        if (hit.getDirection() != net.minecraft.core.Direction.UP) return net.minecraft.world.InteractionResult.PASS;
        return level.getBlockEntity(pos) instanceof CeramicJugBlockEntity jug
            ? DrinkFluidConsumption.interact(jug.fluidHandler(hit.getDirection()), player) : net.minecraft.world.InteractionResult.PASS;
    }

    @Override public void setPlacedBy(
        Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof CeramicJugBlockEntity jug) {
            jug.loadFromItem(stack);
        }
    }

    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof CeramicJugBlockEntity jug) jug.writeToItem(stack);
        return stack;
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof CeramicJugBlockEntity jug) jug.writeToItem(stack);
        return List.of(stack);
    }
}
