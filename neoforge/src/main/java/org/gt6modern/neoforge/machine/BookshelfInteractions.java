// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.BookshelfState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** No GUI: inherited wrench facing, front/back selection and authoritative book tools/swaps. */
final class BookshelfInteractions {
    private BookshelfInteractions() {}

    static void appendTooltips(List<Component> lines) {
        lines.add(Component.translatable("tooltip.gt6modern.bookshelf.no_gui"));
        lines.add(Component.translatable("tooltip.gt6modern.bookshelf.tools"));
    }

    static int slot(BlockState state, BlockPos pos, BlockHitResult hit) {
        return BookshelfState.slotIndex(
            AttachmentDirections.attachmentSide(state.getValue(HorizontalDirectionalBlock.FACING)),
            AttachmentDirections.attachmentSide(hit.getDirection()),
            hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
    }

    static InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity host) || host.bookshelf() == null) {
            return InteractionResult.PASS;
        }
        int slot = slot(state, pos, hit);
        if (slot < 0) return InteractionResult.PASS;
        if (!level.isClientSide && host.canUseStorage(player)) {
            if (host.bookshelf().click(slot, player.isShiftKeyDown(), player.getMainHandItem(), player.getInventory())) {
                broadcast(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity host) || host.bookshelf() == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player.getItemInHand(hand) != held) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Retained covers own their tools even after rotation puts them on a book face.
        var installedCover = host.attachments().attachment(AttachmentDirections.attachmentSide(hit.getDirection()));
        if (installedCover.filter(cover -> org.gt6modern.core.attachment.CraftingCoverState.isCrafting(cover.id())).isPresent()
                && ToolItemStateAdapter.supportsAction(held, "crowbar")) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean robotArmCover = installedCover
            .filter(cover -> org.gt6modern.core.attachment.RobotArmCoverProfile.find(cover.id()).isPresent()).isPresent();
        boolean paidTransportCover = robotArmCover || installedCover
            .filter(cover -> org.gt6modern.core.attachment.ConveyorCoverProfile.find(cover.id()).isPresent()
                || org.gt6modern.core.attachment.PumpCoverProfile.find(cover.id()).isPresent()).isPresent();
        if (paidTransportCover && (ToolItemStateAdapter.supportsAction(held, "crowbar")
                || ToolItemStateAdapter.supportsAction(held, "screwdriver"))
                || robotArmCover && (ToolItemStateAdapter.supportsAction(held, "monkeywrench")
                    || ToolItemStateAdapter.supportsAction(held, "magnifyingglass"))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // MultiTileEntityBookShelf delegates tools to FacingSingle before selecting a book slot.
        if (ToolItemStateAdapter.supportsAction(held, "wrench")) {
            Direction target = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
                hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
            if (target == null || target.getAxis().isVertical()) return ItemInteractionResult.FAIL;
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (!host.canUseStorage(player) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return ItemInteractionResult.FAIL;
            var prepared = ToolItemStateAdapter.prepareUse(held, "wrench", 10000L, level.random);
            if (prepared.isEmpty()) return ItemInteractionResult.FAIL;
            // Source tool rotation retains installed covers on their world sides. It also pays
            // the full facing work when the selected valid direction equals the current one.
            level.setBlock(pos, host.getBlockState().setValue(HorizontalDirectionalBlock.FACING, target), 3);
            ToolItemStateAdapter.write(held, prepared.get());
            broadcast(player);
            return ItemInteractionResult.SUCCESS;
        }
        int slot = slot(state, pos, hit);
        if (slot < 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!host.canUseStorage(player)) return ItemInteractionResult.FAIL;
        CatalogBookshelfRuntime shelf = host.bookshelf();
        String tool = ToolItemStateAdapter.supportsAction(held, "pincers") ? "pincers"
            : ToolItemStateAdapter.supportsAction(held, "magnifyingglass") ? "magnifyingglass" : null;
        if (tool != null) {
            ItemStack present = shelf.stackInSlot(slot);
            if (present.isEmpty()) return ItemInteractionResult.SUCCESS;
            var prepared = player.isCreative() ? ToolItemStateAdapter.read(held)
                : ToolItemStateAdapter.prepareUse(held, tool, 1L, level.random);
            if (prepared.isEmpty()) return ItemInteractionResult.FAIL;
            if (tool.equals("pincers")) {
                if (!shelf.retrieve(slot, player.getInventory())) return ItemInteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(present.getDisplayName(), false);
            }
            if (!player.isCreative()) ToolItemStateAdapter.write(held, prepared.get());
            broadcast(player);
            return ItemInteractionResult.SUCCESS;
        }
        if (shelf.click(slot, player.isShiftKeyDown(), held, player.getInventory())) broadcast(player);
        return ItemInteractionResult.SUCCESS;
    }

    private static void broadcast(Player player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
    }
}
