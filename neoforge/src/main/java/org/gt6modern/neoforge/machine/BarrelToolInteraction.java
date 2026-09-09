// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BarrelOperatingState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Source barrel actions consume the shared tool owner's source-work contract. */
final class BarrelToolInteraction {
    private BarrelToolInteraction() { }
    static ItemInteractionResult use(BlockEntity entity, IFluidHandler tank, BarrelOperatingState state,
        Runnable clearEmptyFilter, ItemStack held, Player player, InteractionHand hand) {
        String action = null;
        for (String candidate : new String[]{"softhammer", "plunger", "wrench", "monkeywrench", "magnifyingglass"}) {
            if (ToolItemStateAdapter.supportsAction(held, candidate)) { action = candidate; break; }
        }
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var level = entity.getLevel();
        if (level == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        var beforeItem = held.copy();
        var beforeFluid = tank.getFluidInTank(0).copy();
        var beforeMode = state.snapshot();
        long work = action.equals("plunger") ? Math.min(1000, beforeFluid.getAmount())
            : action.equals("magnifyingglass") ? 1 : 10000;
        if (work <= 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var prepared = ToolItemStateAdapter.prepareUse(held, action, work, level.random);
        if (prepared.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var live = player.getItemInHand(hand);
        var currentFluid = tank.getFluidInTank(0);
        if (live != held || !ItemStack.isSameItemSameComponents(live, beforeItem) || live.getCount() != beforeItem.getCount()
            || entity.isRemoved() || level.getBlockEntity(entity.getBlockPos()) != entity || !beforeMode.equals(state.snapshot())
            || beforeFluid.getAmount() != currentFluid.getAmount()
            || !beforeFluid.isEmpty() && !FluidStack.isSameFluidSameComponents(beforeFluid, currentFluid)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        switch (action) {
            case "softhammer" -> {
                if (beforeFluid.isEmpty()) clearEmptyFilter.run();
                state.softHammer(!beforeFluid.isEmpty());
                if (beforeMode.mode() != state.snapshot().mode()) feedback(player, state.sealed() ? "sealed" : "normal");
            }
            case "plunger" -> {
                var removed = tank.drain((int) work, IFluidHandler.FluidAction.EXECUTE);
                if (removed.getAmount() != work) {
                    if (!removed.isEmpty()) tank.fill(removed, IFluidHandler.FluidAction.EXECUTE);
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                state.resetProgress();
            }
            case "magnifyingglass" -> {
                feedback(player, state.automaticOutput() ? "auto_output_enabled" : "auto_output_disabled");
                FluidContainerToolInteraction.report(player, tank);
                if (!beforeFluid.isEmpty() && state.sealed()) feedback(player, "sealed");
            }
            default -> {
                state.toggleAutomaticOutput();
                feedback(player, state.automaticOutput() ? "auto_output_enabled" : "auto_output_disabled");
            }
        }
        ToolItemStateAdapter.write(live, prepared.orElseThrow());
        entity.setChanged();
        return ItemInteractionResult.sidedSuccess(false);
    }
    private static void feedback(Player player, String mode) {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.gt6modern.barrel." + mode), false);
    }
}
