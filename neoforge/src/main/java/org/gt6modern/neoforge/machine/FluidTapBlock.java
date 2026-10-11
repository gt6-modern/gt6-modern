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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.FluidTapCauldronPlan;
import org.gt6modern.core.machine.FluidTapDefinition;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;

/** Six catalog fluid taps with a host-facing, server-owned transactional controller. */
public final class FluidTapBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
        HorizontalDirectionalBlock.FACING;
    private static final ResourceLocation ENDER_GARBAGE_BIN_ITEM =
        ResourceLocation.parse("gt6modern:machine/storage_item/32709");

    private final NamespacedId machineId;
    private final FluidTapDefinition definition;

    public FluidTapBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.machineId = entry.id();
        this.definition = FluidTapDefinition.forLegacyId(entry.legacyId());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public NamespacedId machineId() {
        return machineId;
    }

    public FluidTapDefinition definition() {
        return definition;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction towardHost = facingTowardHost(context.getClickedFace());
        return towardHost != null
            ? defaultBlockState().setValue(FACING, towardHost)
            : null;
    }

    static Direction facingTowardHost(Direction clickedFace) {
        if (clickedFace == null) return null;
        Direction towardHost = clickedFace.getOpposite();
        return towardHost.getAxis().isHorizontal() ? towardHost : null;
    }

    static Direction sidePresentedToHost(Direction facing) {
        if (facing == null || !facing.getAxis().isHorizontal()) {
            throw new IllegalArgumentException("Fluid tap facing must be horizontal");
        }
        return facing.getOpposite();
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
        if (!(hostEntity instanceof FluidTapHost host)) return;
        FluidTapTransactionalSource opened = host.openFluidTapSource(sidePresentedToHost(facing));
        if (opened == null) return;
        try (FluidTapTransactionalSource source = opened) {
            // Legacy dispatches the voiding-item branch before inspecting gas/acid metadata.
            if (isVoidingItem(held)) {
                FluidTapTransfer.voidAll(source);
                return;
            }
            FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            if (offered.isEmpty() || !FluidTapTransfer.isAllowed(definition, offered)) return;
            if (held.isEmpty()) {
                activateEmptyHand(level, pos, source, offered);
            } else {
                activateHeldContainer(player, hand, source, held);
            }
        }
    }

    private void activateEmptyHand(
        Level level,
        BlockPos tapPos,
        FluidTapTransactionalSource source,
        FluidStack offered
    ) {
        BlockPos targetPos = tapPos.below();
        if (!level.hasChunkAt(targetPos)) return;
        BlockState targetState = level.getBlockState(targetPos);
        if (targetState.is(Blocks.CAULDRON) || targetState.is(Blocks.WATER_CAULDRON)) {
            int currentLevel = targetState.is(Blocks.WATER_CAULDRON)
                ? targetState.getValue(LayeredCauldronBlock.LEVEL) : 0;
            FluidTapTransfer.cauldronPlan(definition, offered, currentLevel).ifPresent(plan ->
                transferToCauldron(source, offered, plan, targetState, new CauldronWorldAccess() {
                    @Override public BlockState current() { return level.getBlockState(targetPos); }
                    @Override public boolean set(BlockState state) {
                        return level.setBlock(targetPos, state, Block.UPDATE_ALL);
                    }
                })
            );
            return;
        }
        BlockEntity targetEntity = level.getBlockEntity(targetPos);
        if (targetEntity instanceof FluidTapFillableHost fillable) {
            IFluidHandler target = fillable.fluidTapTarget(Direction.UP);
            if (target != null) transferToTopOpen(definition, source, target);
        }
        // Sandwich, XP/Mob essence and optional OpenBlocks paths are explicitly deferred.
    }

    static int transferToTopOpen(
        FluidTapDefinition definition,
        FluidTapTransactionalSource source,
        IFluidHandler target
    ) {
        return FluidTapTransfer.fillTopOpenTarget(definition, source, target);
    }

    private void activateHeldContainer(
        Player player,
        InteractionHand hand,
        FluidTapTransactionalSource source,
        ItemStack held
    ) {
        FluidTapTransfer.HeldContainerFill preview =
            FluidTapTransfer.previewHeldContainer(definition, source, held);
        if (!preview.transferred()) return;
        boolean creative = player.getAbilities().instabuild;
        boolean replaceHand = !creative && held.getCount() == 1;
        if (!replaceHand && !canStore(player.getInventory(), preview.filledContainer())) return;

        FluidTapTransfer.HeldContainerFill filled =
            FluidTapTransfer.fillHeldContainer(definition, source, held);
        if (!filled.transferred()) return;
        if (filled.transferredMb() != preview.transferredMb()
            || !ItemStack.isSameItemSameComponents(
                filled.filledContainer(), preview.filledContainer()
            )) {
            rollbackFilledContainer(source, filled);
            throw new IllegalStateException("Held fluid container changed after tap preflight");
        }

        if (replaceHand) {
            player.setItemInHand(hand, filled.filledContainer());
            return;
        }
        ItemStack output = filled.filledContainer().copy();
        boolean inserted = player.getInventory().add(output) && output.isEmpty();
        if (!inserted) {
            rollbackFilledContainer(source, filled);
            return;
        }
        if (!creative) held.shrink(1);
    }

    public static boolean transferToCauldron(
        FluidTapTransactionalSource source,
        FluidStack offered,
        FluidTapCauldronPlan plan,
        BlockState before,
        CauldronWorldAccess world
    ) {
        FluidStack drained = source.drain(
            offered.copyWithAmount(plan.drainMb()), IFluidHandler.FluidAction.EXECUTE
        );
        if (drained.isEmpty()) return false;
        if (!drained.is(offered.getFluid()) || drained.getAmount() != plan.drainMb()) {
            source.restoreExactly(drained);
            return false;
        }
        BlockState desired = Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, plan.resultingLevel());
        try {
            if (world.set(desired) && world.current().equals(desired)) return true;
        } catch (RuntimeException failure) {
            try {
                compensateCauldron(source, drained, before, world);
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
        compensateCauldron(source, drained, before, world);
        return false;
    }

    private static void compensateCauldron(
        FluidTapTransactionalSource source,
        FluidStack drained,
        BlockState before,
        CauldronWorldAccess world
    ) {
        RuntimeException failure = null;
        if (!world.current().equals(before)) {
            try {
                if (!world.set(before) || !world.current().equals(before)) {
                    failure = new IllegalStateException("Fluid tap could not restore cauldron state");
                }
            } catch (RuntimeException exception) {
                failure = exception;
            }
        }
        try {
            source.restoreExactly(drained);
        } catch (RuntimeException exception) {
            if (failure == null) failure = exception;
            else failure.addSuppressed(exception);
        }
        if (failure != null) throw failure;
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
        FluidTapTransfer.HeldContainerFill filled
    ) {
        IFluidHandlerItem handler = FluidUtil.getFluidHandler(filled.filledContainer().copy())
            .orElseThrow(() -> new IllegalStateException("Filled tap result lost its fluid handler"));
        FluidStack restored = handler.drain(
            filled.transferredMb(), IFluidHandler.FluidAction.EXECUTE
        );
        if (restored.isEmpty() || restored.getAmount() != filled.transferredMb()) {
            throw new IllegalStateException("Filled tap result could not be rolled back exactly");
        }
        source.restoreExactly(restored);
    }

    public interface CauldronWorldAccess {
        BlockState current();
        boolean set(BlockState state);
    }
}
