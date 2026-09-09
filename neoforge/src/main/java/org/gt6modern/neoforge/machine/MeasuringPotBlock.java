// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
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
import java.util.function.BooleanSupplier;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Half-height, top-port-only platform shell for the four Measuring Pot identities. */
public final class MeasuringPotBlock extends BaseEntityBlock {
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
        Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type
    ) {
        return level.isClientSide ? null : FluidContainerRain::tick;
    }
    public static final MapCodec<MeasuringPotBlock> CODEC = simpleCodec(MeasuringPotBlock::new);
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 8, 12);
    private final NamespacedId machineId;

    public MeasuringPotBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.machineId = null;
    }
    public MeasuringPotBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.machineId = entry.id();
    }
    public NamespacedId machineId() { return machineId; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return machineId == null ? null : new MeasuringPotBlockEntity(pos, state); }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
        net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof MeasuringPotBlockEntity pot) pot.loadFromItem(stack);
    }
    @Override public ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
        var stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof MeasuringPotBlockEntity pot) pot.writeToItem(stack);
        return stack;
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var stack = new ItemStack(this);
        var entity = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (entity instanceof MeasuringPotBlockEntity pot) pot.writeToItem(stack);
        return java.util.List.of(stack);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        var tool = FluidContainerToolInteraction.use(level, pos, stack, player, hand);
        if (tool != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return tool;
        // Legacy player container use is allowed from the clicked side, while automation is top-only.
        return heldFluidInteraction(level.isClientSide, () -> FluidUtil.interactWithFluidHandler(
            player, hand, level, pos, net.minecraft.core.Direction.UP
        ));
    }

    /** Keeps client prediction non-mutating; the executing transfer is server authority only. */
    static ItemInteractionResult heldFluidInteraction(boolean clientSide, BooleanSupplier serverTransfer) {
        if (clientSide) return ItemInteractionResult.sidedSuccess(true);
        serverTransfer.getAsBoolean();
        // A held stack is consumed by this interaction even when it has no transferable fluid.
        return ItemInteractionResult.sidedSuccess(false);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (hit.getDirection().getAxis().isVertical()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MeasuringPotBlockEntity pot) {
            long limit = pot.adjustLimit(true, false, hit.getLocation().y - pos.getY(), player.isShiftKeyDown());
            player.displayClientMessage(Component.translatable("message.gt6modern.measuring_pot.limit", limit), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
