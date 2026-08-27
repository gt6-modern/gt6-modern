// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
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
        Direction facing = context.getClickedFace().getOpposite();
        return facing == Direction.UP ? null : defaultBlockState().setValue(FACING, facing);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) activate(level, pos, state, player, hand, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    private void activate(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, ItemStack held) {
        if (held.isEmpty()) return;
        Direction facing = state.getValue(FACING);
        BlockEntity entity = level.getBlockEntity(pos.relative(facing));
        if (!(entity instanceof FluidFunnelHost host)) return;
        ItemStack one = held.copyWithCount(1);
        IFluidHandlerItem container = FluidUtil.getFluidHandler(one).orElse(null);
        if (container == null) return;
        FluidStack offered = container.drain(Integer.MAX_VALUE, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
        if (!FluidFunnelTransfer.isAllowed(definition, offered)) return;
        FluidFunnelTransactionalTarget opened = host.openFluidFunnelTarget(facing.getOpposite());
        if (opened == null) return;
        try (FluidFunnelTransactionalTarget target = opened) {
        // Full containers are replaced in-hand; no multi-stack mutation is performed until a
        // successful isolated transfer has returned its exact output.
        FluidFunnelTransfer.Result result = FluidFunnelTransfer.transfer(held, container, target);
        if (result.transferredMb() == 0) return;
        if (held.getCount() == 1) {
            player.setItemInHand(hand, result.producedContainer().isEmpty() ? result.remainingHeld() : result.producedContainer());
            return;
        }
        ItemStack output = result.producedContainer().copy();
        if (output.isEmpty() || !(player.getInventory().add(output) && output.isEmpty())) {
            target.removeExactly(offered.copyWithAmount(result.transferredMb()));
            return;
        }
        held.shrink(1);
        }
    }
}
