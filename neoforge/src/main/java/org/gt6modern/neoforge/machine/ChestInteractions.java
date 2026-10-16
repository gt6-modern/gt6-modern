// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Finite 54-by-36 source wrench/pincers path for ordinary metal Chests. */
final class ChestInteractions {
    private ChestInteractions() { }

    static ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity host) || !host.isMaterialChest()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (host.hasUnreadableChestSnapshot()) return ItemInteractionResult.FAIL;
        if (player.getItemInHand(hand) != held) return ItemInteractionResult.FAIL;
        String action = ToolItemStateAdapter.supportsAction(held, "wrench") ? "wrench"
            : ToolItemStateAdapter.supportsAction(held, "pincers") ? "pincers"
            : ToolItemStateAdapter.supportsAction(held, "crowbar") ? "crowbar" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Direction target = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
            hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
        if (action.equals("wrench") && (target == null || target.getAxis().isVertical())) return ItemInteractionResult.FAIL;
        if (action.equals("crowbar") && !host.hasChestLegacyCover(AttachmentDirections.attachmentSide(hit.getDirection()))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!host.canUseStorage(player) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        if (action.equals("wrench")) {
            var paid = ToolItemStateAdapter.prepareUse(held, action, 10000, level.random);
            if (paid.isEmpty()) return ItemInteractionResult.FAIL;
            if (target != state.getValue(HorizontalDirectionalBlock.FACING)
                    && !level.setBlock(pos, state.setValue(HorizontalDirectionalBlock.FACING, target), 3)) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(held, paid.get());
        } else if (action.equals("crowbar")) {
            var paid = ToolItemStateAdapter.prepareUse(held, action, 10000, level.random);
            boolean conveyor = host.chestLegacyCoverId(AttachmentDirections.attachmentSide(hit.getDirection()))
                .flatMap(org.gt6modern.core.attachment.ConveyorCoverProfile::find).isPresent();
            boolean pump = host.chestLegacyCoverId(AttachmentDirections.attachmentSide(hit.getDirection()))
                .flatMap(org.gt6modern.core.attachment.PumpCoverProfile::find).isPresent();
            boolean robotArm = host.chestLegacyCoverId(AttachmentDirections.attachmentSide(hit.getDirection()))
                .flatMap(org.gt6modern.core.attachment.RobotArmCoverProfile::find).isPresent();
            if (paid.isEmpty() || (conveyor || pump || robotArm) && paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
            var cover = host.removeChestLegacyCover(AttachmentDirections.attachmentSide(hit.getDirection()));
            if (cover.isEmpty()) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(held, paid.get());
            ItemStack returned = SideAttachmentInteractions.returnedCover(cover.get());
            if (!player.addItem(returned)) player.drop(returned, false);
        } else {
            Transfer transfer = preview(host.chest(), player.getInventory());
            var paid = ToolItemStateAdapter.prepareUse(held, action, Math.max(1, transfer.count()), level.random);
            if (paid.isEmpty()) return ItemInteractionResult.FAIL;
            // Mutate the already-owned tool before committing; ordinary inventory slots include
            // the held tool, so preserve its new state instead of replacing it with the preview copy.
            ToolItemStateAdapter.write(held, paid.get());
            transfer.commit(host.chest(), player.getInventory());
            if (transfer.count() > 0) level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F, 1.0F);
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        return ItemInteractionResult.SUCCESS;
    }

    record Transfer(List<ItemStack> originalPlayer, List<ItemStack> chest, List<ItemStack> player, int count) {
        void commit(Container source, Container destination) {
            for (int i = 0; i < chest.size(); i++) source.setItem(i, chest.get(i));
            for (int i = 0; i < player.size(); i++) {
                if (!ItemStack.matches(originalPlayer.get(i), player.get(i))) destination.setItem(i, player.get(i));
            }
        }
    }
    static Transfer preview(Container source, Container destination) {
        List<ItemStack> chest = new ArrayList<>(54), player = new ArrayList<>(36), original = new ArrayList<>(36);
        for (int i = 0; i < 54; i++) chest.add(source.getItem(i).copy());
        for (int i = 0; i < 36; i++) { player.add(destination.getItem(i).copy()); original.add(destination.getItem(i).copy()); }
        int moved = 0;
        for (int i = 0; i < 54; i++) for (int j = 0; j < 36; j++) {
            if (!player.get(j).isEmpty() && ItemStack.isSameItemSameComponents(chest.get(i), player.get(j))) {
                moved += move(chest, player, i, j, destination);
            }
        }
        for (int stage = 0; stage < 4; stage++) {
            if (stage > 0 && moved > 0) break;
            for (int i = 0; i < 54; i++) {
                ItemStack stack = chest.get(i);
                if (stack.isEmpty() || !eligible(stack, stage)) continue;
                for (int j = 9; j < 36; j++) moved += move(chest, player, i, j, destination);
            }
        }
        return new Transfer(original, chest, player, moved);
    }
    private static boolean eligible(ItemStack stack, int stage) {
        boolean state = !stack.getComponentsPatch().isEmpty();
        return switch (stage) {
            case 0 -> stack.getMaxStackSize() > 1 && !state;
            case 1 -> stack.getMaxStackSize() > 1;
            case 2 -> state;
            default -> true;
        };
    }
    private static int move(List<ItemStack> source, List<ItemStack> dest, int i, int j, Container inventory) {
        ItemStack stack = source.get(i), present = dest.get(j);
        if (stack.isEmpty() || !inventory.canPlaceItem(j, stack)
                || !present.isEmpty() && !ItemStack.isSameItemSameComponents(stack, present)) return 0;
        int limit = Math.min(stack.getMaxStackSize(), inventory.getMaxStackSize(stack));
        int moved = Math.min(stack.getCount(), Math.max(0, limit - present.getCount()));
        if (moved == 0) return 0;
        dest.set(j, stack.copyWithCount(present.getCount() + moved));
        stack.shrink(moved);
        return moved;
    }
}
