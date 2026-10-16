// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.gt6modern.core.machine.storage.CompartmentDrawerLayout;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * Interaction helper for Drawer and Locker machines. The front face opens the
 * drawer menu or swaps locker contents on an empty hand. Ordinary held items
 * fall through to the vanilla default so {@code useWithoutItem} still runs,
 * avoiding double swaps. A monkeywrench on a Drawer toggles sided access.
 *
 * <p>Invoked after {@link SideAttachmentInteractions} so installed covers keep
 * interaction priority.</p>
 */
final class DrawerLockerInteractions {

    private static final String ACTION_MONKEYWRENCH = "monkeywrench";
    private static final long MONKEYWRENCH_WORK = 10000L;

    private DrawerLockerInteractions() {
    }

    static InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }

        Direction front = machine.locker() != null ? machine.facing() : state.getValue(HorizontalDirectionalBlock.FACING);
        if (hit.getDirection() != front) {
            return InteractionResult.PASS;
        }

        CatalogDrawerRuntime drawer = machine.drawer();
        if (drawer != null) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (!machine.canUseStorage(player)) {
                return InteractionResult.PASS;
            }
            double localX = hit.getLocation().x - pos.getX();
            double localY = hit.getLocation().y - pos.getY();
            double localZ = hit.getLocation().z - pos.getZ();
            int compartment = CompartmentDrawerLayout.compartment(
                    AttachmentDirections.attachmentSide(front), localX, localY, localZ);
            ItemStack icon = state.getBlock().asItem().getDefaultInstance();
            Component title = state.getBlock().asItem().getName(icon);
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> machine.canUseStorage(p)
                            ? drawer.createMenu(id, inventory, compartment)
                            : null,
                    title));
            return InteractionResult.SUCCESS;
        }

        CatalogLockerRuntime locker = machine.locker();
        if (locker != null) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (!machine.canUseStorage(player)) {
                return InteractionResult.PASS;
            }
            if (locker.swapWith(player)) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                player.getInventory().setChanged();
                player.inventoryMenu.broadcastChanges();
                player.containerMenu.broadcastChanges();
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    static ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (machine.drawer() == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isEmpty() || !ToolItemStateAdapter.supportsAction(stack, ACTION_MONKEYWRENCH)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player.getItemInHand(hand) != stack) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.sidedSuccess(true);
        }

        if (!machine.canUseStorage(player)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        var prepared = ToolItemStateAdapter.prepareUse(
                stack, ACTION_MONKEYWRENCH, MONKEYWRENCH_WORK, level.random);
        if (prepared.isEmpty()) {
            return ItemInteractionResult.FAIL;
        }
        ToolItemStateAdapter.write(stack, prepared.get());

        CatalogDrawerRuntime drawer = machine.drawer();
        boolean sided = !drawer.isSidedAccess();
        drawer.setSidedAccess(sided);
        machine.invalidateCapabilities();
        level.sendBlockUpdated(pos, state, state, 3);

        Component feedback = Component.translatable(sided
                ? "message.gt6modern.drawer.access_sided"
                : "message.gt6modern.drawer.access_anywhere");
        player.displayClientMessage(feedback, true);
        return ItemInteractionResult.SUCCESS;
    }
}
