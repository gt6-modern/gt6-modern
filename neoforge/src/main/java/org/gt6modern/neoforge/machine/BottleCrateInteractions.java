// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.BottleCrateState;

/** Every face selects X/Z cells; unchanged empty cells pass to normal offhand evaluation. */
final class BottleCrateInteractions {
    private BottleCrateInteractions() {}
    static InteractionResult useWithoutItem(Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return click(level, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    static ItemInteractionResult useItemOn(ItemStack held, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand) != held) return ItemInteractionResult.FAIL;
        InteractionResult result = click(level, pos, player, hand, hit);
        return result == InteractionResult.PASS ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
            : result == InteractionResult.FAIL ? ItemInteractionResult.FAIL : ItemInteractionResult.SUCCESS;
    }
    private static InteractionResult click(Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine) || machine.bottleCrate() == null) {
            return InteractionResult.PASS;
        }
        if (machine.hasUnreadableBottleCrateSnapshot()) return InteractionResult.FAIL;
        ItemStack held = player.getItemInHand(hand);
        if (ToolItemStateAdapter.supportsAction(held, "wrench")) {
            Direction target = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
                hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
            if (target == null || target.getAxis().isVertical()) return InteractionResult.FAIL;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!machine.canUseStorage(player) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return InteractionResult.FAIL;
            var prepared = ToolItemStateAdapter.prepareUse(held, "wrench", 10000L, level.random);
            if (prepared.isEmpty()) return InteractionResult.FAIL;
            level.setBlock(pos, machine.getBlockState().setValue(HorizontalDirectionalBlock.FACING, target), 3);
            ToolItemStateAdapter.write(held, prepared.get());
            player.getInventory().setChanged();
            return InteractionResult.SUCCESS;
        }
        int slot = BottleCrateState.slotAt(hit.getLocation().x - pos.getX(), hit.getLocation().z - pos.getZ());
        if (slot < 0) return InteractionResult.FAIL;
        boolean occupied = machine.bottleCrate().isOccupiedForInteraction(slot, level.isClientSide);
        // This must also run on the client: SUCCESS there prevents its normal hand loop
        // from ever sending an offhand request after an empty/non-bottle main hand.
        if (!occupied && !CatalogBottleCrateRuntime.canInsertWholeStack(held)) return InteractionResult.PASS;
        if (!level.isClientSide && !machine.bottleCrate().swapWith(player, hand, slot) && !occupied) {
            return InteractionResult.PASS;
        }
        // An occupied cell consumes even a full-inventory refusal, so one click cannot
        // retry the same withdrawal through the other hand or use the held item.
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
