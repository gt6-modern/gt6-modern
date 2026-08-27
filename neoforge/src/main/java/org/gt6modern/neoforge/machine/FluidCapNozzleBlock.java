// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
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
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.FluidCapNozzleDefinition;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Dedicated horizontal attachment whose host operation remains {@code capnozzleFill}. */
public final class FluidCapNozzleBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", Direction.Plane.HORIZONTAL);
    private final NamespacedId machineId;
    private final FluidCapNozzleDefinition definition;

    public FluidCapNozzleBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        machineId = entry.id();
        definition = FluidCapNozzleDefinition.forLegacyId(entry.legacyId());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    public NamespacedId machineId() { return machineId; }
    public FluidCapNozzleDefinition definition() { return definition; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = facingTowardHost(context.getClickedFace());
        return facing == null ? null : defaultBlockState().setValue(FACING, facing);
    }
    public static Direction facingTowardHost(Direction clickedFace) {
        if (clickedFace == null || !clickedFace.getAxis().isHorizontal()) return null;
        Direction towardHost = clickedFace.getOpposite();
        return towardHost;
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                                        BlockPos pos, Player player, InteractionHand hand,
                                                        BlockHitResult hit) {
        if (!level.isClientSide) activate(level, pos, state, player, hand, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private void activate(Level level, BlockPos pos, BlockState state, Player player,
                          InteractionHand hand, ItemStack held) {
        if (held.isEmpty()) return;
        Direction facing = state.getValue(FACING);
        BlockPos hostPos = pos.relative(facing);
        if (!level.hasChunkAt(hostPos)) return;
        BlockEntity entity = level.getBlockEntity(hostPos);
        if (!(entity instanceof FluidCapNozzleHost host)) return;
        IFluidHandlerItem classifier = isolatedHandler(held);
        if (classifier == null) return;
        FluidStack offered = classifier.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!FluidCapNozzleTransfer.isAllowed(definition, offered)) return;
        FluidCapNozzleTransactionalTarget opened = host.openFluidCapNozzleTarget(facing.getOpposite());
        if (opened == null) return;
        try (FluidCapNozzleTransactionalTarget target = opened) {
            IFluidHandlerItem previewHandler = isolatedHandler(held);
            if (previewHandler == null) return;
            var preview = FluidCapNozzleTransfer.preview(definition, held, previewHandler, target);
            if (preview.transferredMb() == 0) return;
            boolean replaceHand = held.getCount() == 1;
            if (!replaceHand && !canCommitOutput(player.getInventory(), preview.producedContainer())) return;
            IFluidHandlerItem executeHandler = isolatedHandler(held);
            if (executeHandler == null) return;
            var result = FluidCapNozzleTransfer.transfer(definition, held, executeHandler, target);
            if (!sameResult(preview, result)) {
                throw new IllegalStateException("Held gas container changed after cap nozzle preflight");
            }
            if (!commitPlayerResult(
                    player.getInventory(), held, result,
                    replacement -> player.setItemInHand(hand, replacement)
                )) return;
            target.commit();
        }
    }

    private static IFluidHandlerItem isolatedHandler(ItemStack held) {
        return FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
    }
    static boolean canCommitOutput(Inventory inventory, ItemStack output) {
        if (output.isEmpty()) return true;
        int mergeSlot = inventory.getSlotWithRemainingSpace(output);
        if (mergeSlot >= 0) {
            ItemStack existing = inventory.getItem(mergeSlot);
            return existing.getMaxStackSize() - existing.getCount() >= output.getCount();
        }
        return inventory.getFreeSlot() >= 0 && output.getCount() <= output.getMaxStackSize();
    }
    static boolean sameResult(FluidCapNozzleTransfer.Result expected, FluidCapNozzleTransfer.Result actual) {
        return expected.transferredMb() == actual.transferredMb()
            && FluidStack.isSameFluidSameComponents(expected.transferredFluid(), actual.transferredFluid())
            && sameStack(expected.remainingHeld(), actual.remainingHeld())
            && sameStack(expected.producedContainer(), actual.producedContainer());
    }
    private static boolean sameStack(ItemStack expected, ItemStack actual) {
        return ItemStack.isSameItemSameComponents(expected, actual) && expected.getCount() == actual.getCount();
    }

    static boolean commitPlayerResult(
        Inventory inventory,
        ItemStack held,
        FluidCapNozzleTransfer.Result result,
        java.util.function.Consumer<ItemStack> replaceHand
    ) {
        if (held.getCount() == 1) {
            replaceHand.accept(result.producedContainer().isEmpty()
                ? result.remainingHeld() : result.producedContainer());
            return true;
        }
        ItemStack output = result.producedContainer().copy();
        if (!insertOutputExactly(inventory, output)) return false;
        held.shrink(1); // Legacy consumes full-container inputs in creative too.
        return true;
    }

    private static boolean insertOutputExactly(Inventory inventory, ItemStack output) {
        if (output.isEmpty()) return true;
        if (!canCommitOutput(inventory, output)) return false;
        int mergeSlot = inventory.getSlotWithRemainingSpace(output);
        if (mergeSlot >= 0) {
            inventory.getItem(mergeSlot).grow(output.getCount());
            return true;
        }
        int freeSlot = inventory.getFreeSlot();
        if (freeSlot < 0) return false;
        inventory.setItem(freeSlot, output.copy());
        return true;
    }
}
