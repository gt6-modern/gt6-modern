// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.FluidFunnelDefinition;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** A host-facing funnel; it deliberately never exposes a generic fluid capability. */
public final class FluidFunnelBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", d -> d != Direction.UP);
    private final NamespacedId machineId;
    private final FluidFunnelDefinition definition;

    public FluidFunnelBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        machineId = entry.id();
        definition = FluidFunnelDefinition.forLegacyId(entry.legacyId());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    public NamespacedId machineId() { return machineId; }
    public FluidFunnelDefinition definition() { return definition; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = facingTowardHost(context.getClickedFace());
        return facing == null ? null : defaultBlockState().setValue(FACING, facing);
    }
    public static Direction facingTowardHost(Direction clickedFace) {
        if (clickedFace == null) return null;
        Direction towardHost = clickedFace.getOpposite();
        return towardHost == Direction.UP ? null : towardHost;
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) activate(level, pos, state, player, hand, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    private void activate(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, ItemStack held) {
        if (held.isEmpty()) return;
        Direction facing = state.getValue(FACING);
        BlockPos hostPos = pos.relative(facing);
        if (!level.hasChunkAt(hostPos)) return;
        BlockEntity entity = level.getBlockEntity(hostPos);
        if (!(entity instanceof FluidFunnelHost host)) return;
        IFluidHandlerItem classifier = isolatedHandler(held);
        if (classifier == null) return;
        FluidStack offered = classifier.drain(
            Integer.MAX_VALUE,
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE
        );
        if (!FluidFunnelTransfer.isAllowed(definition, offered)) return;
        FluidFunnelTransactionalTarget opened = host.openFluidFunnelTarget(facing.getOpposite());
        if (opened == null) return;
        try (FluidFunnelTransactionalTarget target = opened) {
            IFluidHandlerItem previewContainer = isolatedHandler(held);
            if (previewContainer == null) return;
            FluidFunnelTransfer.Result preview = FluidFunnelTransfer.preview(
                definition, held, previewContainer, target
            );
            if (preview.transferredMb() == 0) return;
            boolean replaceHand = held.getCount() == 1;
            if (!replaceHand && !canCommitOutput(player.getInventory(), preview.producedContainer())) return;

            IFluidHandlerItem container = isolatedHandler(held);
            if (container == null) return;
            FluidFunnelTransfer.Result result = FluidFunnelTransfer.transfer(definition, held, container, target);
            if (!sameResult(preview, result)) {
                if (result.transferredMb() > 0) rollbackTarget(target, result.transferredFluid());
                throw new IllegalStateException("Held fluid container changed after funnel preflight");
            }
            if (replaceHand) {
                player.setItemInHand(hand, result.producedContainer().isEmpty()
                    ? result.remainingHeld() : result.producedContainer());
                return;
            }
            ItemStack output = result.producedContainer().copy();
            if (!output.isEmpty() && !(player.getInventory().add(output) && output.isEmpty())) {
                rollbackTarget(target, result.transferredFluid());
                return;
            }
            // Legacy consumes a filled container in creative as well; preserving it would dupe fluid.
            held.shrink(1);
        }
    }

    private static IFluidHandlerItem isolatedHandler(ItemStack held) {
        return FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
    }

    private static boolean sameResult(
        FluidFunnelTransfer.Result expected,
        FluidFunnelTransfer.Result actual
    ) {
        return expected.transferredMb() == actual.transferredMb()
            && FluidStack.isSameFluidSameComponents(expected.transferredFluid(), actual.transferredFluid())
            && ItemStack.isSameItemSameComponents(
                expected.remainingHeld(), actual.remainingHeld()
            )
            && expected.remainingHeld().getCount() == actual.remainingHeld().getCount()
            && ItemStack.isSameItemSameComponents(
                expected.producedContainer(), actual.producedContainer()
            )
            && expected.producedContainer().getCount() == actual.producedContainer().getCount();
    }

    private static void rollbackTarget(
        FluidFunnelTransactionalTarget target,
        FluidStack inserted
    ) {
        FluidStack removed = target.removeExactly(inserted);
        if (removed.isEmpty()
            || !FluidStack.isSameFluidSameComponents(inserted, removed)
            || removed.getAmount() != inserted.getAmount()) {
            throw new IllegalStateException("Fluid funnel target rollback failed");
        }
    }

    /** Empty outputs are a valid commit: a disposable container simply vanishes. */
    static boolean canCommitOutput(Inventory inventory, ItemStack stack) {
        return stack.isEmpty()
            || inventory.getSlotWithRemainingSpace(stack) >= 0 || inventory.getFreeSlot() >= 0;
    }
}
