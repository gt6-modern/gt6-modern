// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Base08 small-container plunger and inspection interactions. */
final class FluidContainerToolInteraction {
    private FluidContainerToolInteraction() { }
    static ItemInteractionResult use(Level level, BlockPos pos, ItemStack held, Player player, InteractionHand hand) {
        String action = ToolItemStateAdapter.supportsAction(held, "plunger") ? "plunger"
            : ToolItemStateAdapter.supportsAction(held, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        var entity = level.getBlockEntity(pos);
        if (entity == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        if (tank == null && entity instanceof FluidTapFillableHost host) tank = host.fluidTapTarget(Direction.UP);
        if (tank == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var before = tank.getFluidInTank(0).copy();
        long work = action.equals("plunger") ? Math.min(1000, before.getAmount()) : 1;
        if (work <= 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var beforeItem = held.copy();
        var prepared = ToolItemStateAdapter.prepareUse(held, action, work, level.random);
        if (prepared.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var current = tank.getFluidInTank(0);
        if (player.getItemInHand(hand) != held || held.getCount() != beforeItem.getCount()
            || !ItemStack.isSameItemSameComponents(held, beforeItem) || entity.isRemoved()
            || level.getBlockEntity(pos) != entity || before.getAmount() != current.getAmount()
            || !before.isEmpty() && !FluidStack.isSameFluidSameComponents(before, current)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (action.equals("plunger")) {
            var simulated = tank.drain((int) work, IFluidHandler.FluidAction.SIMULATE);
            if (simulated.getAmount() != work) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            var removed = tank.drain(simulated, IFluidHandler.FluidAction.EXECUTE);
            if (removed.getAmount() != work) {
                if (!removed.isEmpty()) tank.fill(removed, IFluidHandler.FluidAction.EXECUTE);
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        } else report(player, tank);
        ToolItemStateAdapter.write(held, prepared.orElseThrow());
        entity.setChanged();
        return ItemInteractionResult.sidedSuccess(false);
    }
    static void report(Player player, IFluidHandler tank) {
        var fluid = tank.getFluidInTank(0);
        long amount = tank instanceof CatalogFluidStorageTank catalog ? catalog.storedAmountMb() : fluid.getAmount();
        long capacity = tank instanceof CatalogFluidStorageTank catalog ? catalog.definition().capacityMb() : tank.getTankCapacity(0);
        player.displayClientMessage(Component.translatable("message.gt6modern.fluid_container.contents",
            fluid.isEmpty() ? Component.translatable("message.gt6modern.fluid_container.empty") : fluid.getHoverName(), amount, capacity), false);
    }
}
