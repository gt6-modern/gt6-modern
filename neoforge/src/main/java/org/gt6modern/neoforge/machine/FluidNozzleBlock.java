// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.FluidNozzleDefinition;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Six catalog fluid nozzles with exact host-facing, gas-only server dispatch. */
public final class FluidNozzleBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
        HorizontalDirectionalBlock.FACING;
    private static final ResourceLocation ENDER_GARBAGE_BIN_ITEM =
        ResourceLocation.parse("gt6modern:machine/storage_item/32709");

    private final NamespacedId machineId;
    private final FluidNozzleDefinition definition;

    public FluidNozzleBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        machineId = entry.id();
        definition = FluidNozzleDefinition.forLegacyId(entry.legacyId());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public NamespacedId machineId() { return machineId; }
    public FluidNozzleDefinition definition() { return definition; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction towardHost = FluidTapBlock.facingTowardHost(context.getClickedFace());
        return towardHost == null ? null : defaultBlockState().setValue(FACING, towardHost);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hit
    ) {
        if (!level.isClientSide) activate(level, pos, state, player, hand, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (!level.isClientSide) {
            activate(level, pos, state, player, InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void activate(
        Level level,
        BlockPos pos,
        BlockState state,
        Player player,
        InteractionHand hand,
        ItemStack held
    ) {
        Direction facing = state.getValue(FACING);
        BlockPos hostPos = pos.relative(facing);
        if (!level.hasChunkAt(hostPos)) return;
        BlockEntity hostEntity = level.getBlockEntity(hostPos);
        FluidTapTransactionalSource opened = openNozzleSource(
            hostEntity, FluidTapBlock.sidePresentedToHost(facing)
        );
        if (opened == null) return;
        try (FluidTapTransactionalSource source = opened) {
            // Legacy dispatches the voiding identity before FL.gas and acid checks.
            if (isVoidingItem(held)) {
                FluidTapTransfer.voidAll(source);
                return;
            }
            FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            if (offered.isEmpty() || !FluidNozzleTransfer.isAllowed(definition, offered)) return;
            // The empty-hand XP/Mob/OpenBlocks branches wait for their modern owner APIs.
            if (held.isEmpty()) return;
            activateHeldContainer(player, hand, source, held);
        }
    }

    private void activateHeldContainer(
        Player player,
        InteractionHand hand,
        FluidTapTransactionalSource source,
        ItemStack held
    ) {
        transactHeldContainer(new HeldContainerAccess() {
            @Override public int heldCount() { return held.getCount(); }
            @Override public boolean creative() { return player.getAbilities().instabuild; }
            @Override public boolean canStore(ItemStack output) {
                return FluidNozzleBlock.canStore(player.getInventory(), output);
            }
            @Override public void replaceHand(ItemStack output) {
                player.setItemInHand(hand, output);
            }
            @Override public boolean addOutput(ItemStack output) {
                return player.getInventory().add(output) && output.isEmpty();
            }
            @Override public void shrinkHeld() { held.shrink(1); }
        }, new HeldContainerTransaction() {
            @Override public FluidNozzleTransfer.HeldContainerFill preview() {
                return FluidNozzleTransfer.previewHeldContainer(definition, source, held);
            }
            @Override public FluidNozzleTransfer.HeldContainerFill execute() {
                return FluidNozzleTransfer.fillHeldContainer(definition, source, held);
            }
            @Override public void rollback(FluidNozzleTransfer.HeldContainerFill filled) {
                rollbackFilledContainer(source, filled);
            }
        });
    }

    static boolean transactHeldContainer(
        HeldContainerAccess access,
        HeldContainerTransaction transaction
    ) {
        FluidNozzleTransfer.HeldContainerFill preview = transaction.preview();
        if (!preview.transferred()) return false;
        boolean replaceHand = !access.creative() && access.heldCount() == 1;
        if (!replaceHand && !access.canStore(preview.filledContainer())) return false;

        FluidNozzleTransfer.HeldContainerFill filled = transaction.execute();
        if (!filled.transferred()
            || filled.transferredMb() != preview.transferredMb()
            || !ItemStack.isSameItemSameComponents(
                filled.filledContainer(), preview.filledContainer()
            )) {
            if (filled.transferred()) transaction.rollback(filled);
            throw new IllegalStateException("Held gas container changed after nozzle preflight");
        }

        if (replaceHand) {
            access.replaceHand(filled.filledContainer());
            return true;
        }
        ItemStack output = filled.filledContainer();
        if (!access.addOutput(output)) {
            transaction.rollback(filled);
            return false;
        }
        if (!access.creative()) access.shrinkHeld();
        return true;
    }

    static FluidTapTransactionalSource openNozzleSource(Object hostEntity, Direction side) {
        return hostEntity instanceof FluidNozzleHost host
            ? host.openFluidNozzleSource(side) : null;
    }

    private static boolean isVoidingItem(ItemStack stack) {
        return !stack.isEmpty() && ENDER_GARBAGE_BIN_ITEM.equals(
            BuiltInRegistries.ITEM.getKey(stack.getItem())
        );
    }

    private static boolean canStore(Inventory inventory, ItemStack stack) {
        return inventory.getSlotWithRemainingSpace(stack) >= 0 || inventory.getFreeSlot() >= 0;
    }

    private static void rollbackFilledContainer(
        FluidTapTransactionalSource source,
        FluidNozzleTransfer.HeldContainerFill filled
    ) {
        IFluidHandlerItem handler = FluidUtil.getFluidHandler(filled.filledContainer())
            .orElseThrow(() -> new IllegalStateException("Filled nozzle result lost its fluid handler"));
        FluidStack restored = handler.drain(
            filled.transferredMb(), IFluidHandler.FluidAction.EXECUTE
        );
        if (restored.isEmpty() || restored.getAmount() != filled.transferredMb()) {
            throw new IllegalStateException("Filled nozzle result could not be rolled back exactly");
        }
        source.restoreExactly(restored);
    }

    interface HeldContainerAccess {
        int heldCount();
        boolean creative();
        boolean canStore(ItemStack output);
        void replaceHand(ItemStack output);
        boolean addOutput(ItemStack output);
        void shrinkHeld();
    }

    interface HeldContainerTransaction {
        FluidNozzleTransfer.HeldContainerFill preview();
        FluidNozzleTransfer.HeldContainerFill execute();
        void rollback(FluidNozzleTransfer.HeldContainerFill filled);
    }
}
