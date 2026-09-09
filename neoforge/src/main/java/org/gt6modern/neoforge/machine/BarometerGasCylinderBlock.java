// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Dedicated placed form of the four legacy adjustable barometer gas cylinders. */
public final class BarometerGasCylinderBlock extends BaseEntityBlock {
    public static final MapCodec<BarometerGasCylinderBlock> CODEC =
        simpleCodec(BarometerGasCylinderBlock::new);
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 16, 12);
    private final NamespacedId machineId;
    private final int legacyId;

    public BarometerGasCylinderBlock(BlockBehaviour.Properties properties) {
        super(properties);
        machineId = null;
        legacyId = -1;
    }

    public BarometerGasCylinderBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        machineId = entry.id();
        legacyId = entry.legacyId();
    }

    public NamespacedId machineId() { return machineId; }
    public int legacyId() { return legacyId; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return machineId == null ? null : new BarometerGasCylinderBlockEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
        net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof BarometerGasCylinderBlockEntity cylinder) cylinder.loadFromItem(stack);
    }
    @Override public ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
        var stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof BarometerGasCylinderBlockEntity cylinder) cylinder.writeToItem(stack);
        return stack;
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var stack = new ItemStack(this);
        var entity = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (entity instanceof BarometerGasCylinderBlockEntity cylinder) cylinder.writeToItem(stack);
        return java.util.List.of(stack);
    }
    @Override protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit
    ) {
        var tool = FluidContainerToolInteraction.use(level, pos, stack, player, hand);
        if (tool != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return tool;
        return heldFluidInteraction(level.isClientSide, () -> FluidUtil.interactWithFluidHandler(
            player, hand, level, pos, hit.getDirection()
        ));
    }

    static ItemInteractionResult heldFluidInteraction(
        boolean clientSide, BooleanSupplier serverTransfer
    ) {
        if (clientSide) return ItemInteractionResult.sidedSuccess(true);
        serverTransfer.getAsBoolean();
        return ItemInteractionResult.sidedSuccess(false);
    }

    @Override protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        if (hit.getDirection().getAxis().isVertical()) return InteractionResult.PASS;
        if (!level.isClientSide
            && level.getBlockEntity(pos) instanceof BarometerGasCylinderBlockEntity cylinder) {
            long limit = cylinder.adjustLimit(
                true, false, hit.getLocation().y - pos.getY(), player.isShiftKeyDown()
            );
            player.displayClientMessage(Component.translatable(
                "message.gt6modern.barometer_gas_cylinder.limit", limit
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
