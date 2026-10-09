// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * Tool right-click behaviour for mass storage blocks: one ordered transaction path.
 */
public final class MassStorageToolInteractions {
    private static final String WRENCH = "wrench";
    private static final String CUTTER = "cutter";
    private static final String SCREWDRIVER = "screwdriver";
    private static final String MONKEYWRENCH = "monkeywrench";
    private static final String KNIFE = "knife";
    private static final String MAGNIFYINGGLASS = "magnifyingglass";

    private MassStorageToolInteractions() { }

    public static boolean supportsT1(ItemStack stack) {
        return resolveAction(stack).isPresent();
    }

    public static ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit) {
        // 1. Live hand stack must be a single-role T1 tool.
        ItemStack live = player.getItemInHand(hand);
        Optional<String> action = resolveAction(live);
        if (action.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine) || machine.massStorage() == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        var storage = machine.massStorage();
        String tool = action.get();

        // 2. A cover on the clicked face owns the click.
        Direction clicked = hit.getDirection();
        var attachmentSide = AttachmentDirections.attachmentSide(clicked);
        if (machine.attachments().attachment(attachmentSide).isPresent()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 3. Wrench: derive target before any mutation or cost.
        Direction target = null;
        if (tool.equals(WRENCH)) {
            Vec3 raw = hit.getLocation();
            target = SensorPanelInteractions.wrenchTarget(clicked, raw.x - pos.getX(), raw.y - pos.getY(),
                raw.z - pos.getZ());
            if (target == null || !target.getAxis().isHorizontal()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }

        boolean server = !level.isClientSide;
        if (!server) {
            return ItemInteractionResult.SUCCESS;
        }

        // 4. Server: permission and removal precondition before cost.
        if (!machine.canUseStorage(player) || machine.massStorageRemoval() == null
            || machine.massStorageRemoval().removed()) {
            return ItemInteractionResult.FAIL;
        }

        // 5. Knife: only acts while sealed.
        int mode = storage.mode();
        if (tool.equals(KNIFE) && (mode & MassStorageState.MODE_SEALED) == 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 6. Cost validation exactly once, before any mutation.
        long work = tool.equals(KNIFE) ? 1000L : tool.equals(MAGNIFYINGGLASS) ? 1L : 10000L;
        boolean creative = player.isCreative();
        var prepared = Optional.<org.gt6modern.core.machine.tool.ToolItemState>empty();
        if (!creative) {
            prepared = ToolItemStateAdapter.prepareUse(live, tool, work, level.random);
            if (prepared.isEmpty()) {
                return ItemInteractionResult.FAIL;
            }
        }

        // 7. Perform the effect.
        switch (tool) {
            case WRENCH -> level.setBlock(pos, state.setValue(HorizontalDirectionalBlock.FACING, target), 3);
            case KNIFE -> {
                storage.setMode(mode & ~MassStorageState.MODE_SEALED);
                machine.massStorageRemoval().removed();
            }
            case CUTTER -> {
                boolean on = (mode & MassStorageState.MODE_OVERFLOW) == 0;
                storage.setMode(on ? mode | MassStorageState.MODE_OVERFLOW : mode & ~MassStorageState.MODE_OVERFLOW);
                player.displayClientMessage(Component.translatable(on
                    ? "message.gt6modern.mass_storage.overflow_on"
                    : "message.gt6modern.mass_storage.overflow_off"), true);
            }
            case SCREWDRIVER -> {
                boolean on = (mode & MassStorageState.MODE_RESET_FILTER) == 0;
                storage.setMode(on ? mode | MassStorageState.MODE_RESET_FILTER
                    : mode & ~MassStorageState.MODE_RESET_FILTER);
                player.displayClientMessage(Component.translatable(on
                    ? "message.gt6modern.mass_storage.reset_filter_on"
                    : "message.gt6modern.mass_storage.reset_filter_off"), true);
            }
            case MONKEYWRENCH -> {
                boolean on = (mode & MassStorageState.MODE_AUTO_OUTPUT) == 0;
                storage.setMode(on ? mode | MassStorageState.MODE_AUTO_OUTPUT
                    : mode & ~MassStorageState.MODE_AUTO_OUTPUT);
                player.displayClientMessage(Component.translatable(on
                    ? "message.gt6modern.mass_storage.auto_output_on"
                    : "message.gt6modern.mass_storage.auto_output_off"), true);
            }
            case MAGNIFYINGGLASS -> inspect(storage, player);
            default -> { }
        }
        machine.setChanged();

        // 8. Commit wear to the same live hand once.
        if (!creative) {
            ToolItemStateAdapter.write(live, prepared.get());
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.inventoryMenu.broadcastChanges();
        }
        return ItemInteractionResult.SUCCESS;
    }

    private static void inspect(CatalogMassStorageRuntime storage, Player player) {
        ItemStack filter = storage.filterStack();
        long whole = storage.wholeCount();
        if (!filter.isEmpty()) {
            player.displayClientMessage(
                Component.translatable("message.gt6modern.mass_storage.contains", whole, filter.getHoverName()), false);
        } else if (whole > 0 || storage.partialUnits() > 0) {
            player.displayClientMessage(
                Component.translatable("message.gt6modern.mass_storage.contains", whole), false);
        } else {
            player.displayClientMessage(Component.translatable("message.gt6modern.mass_storage.empty"), false);
        }
        int mode = storage.mode();
        player.displayClientMessage(Component.translatable((mode & MassStorageState.MODE_AUTO_OUTPUT) == 0
            ? "message.gt6modern.mass_storage.auto_output_off"
            : "message.gt6modern.mass_storage.auto_output_on"), false);
        player.displayClientMessage(Component.translatable((mode & MassStorageState.MODE_RESET_FILTER) == 0
            ? "message.gt6modern.mass_storage.reset_filter_off"
            : "message.gt6modern.mass_storage.reset_filter_on"), false);
        player.displayClientMessage(Component.translatable((mode & MassStorageState.MODE_OVERFLOW) == 0
            ? "message.gt6modern.mass_storage.overflow_off"
            : "message.gt6modern.mass_storage.overflow_on"), false);
        if ((mode & MassStorageState.MODE_SEALED) != 0) {
            player.displayClientMessage(Component.translatable("message.gt6modern.mass_storage.sealed"), false);
        }
    }
    private static Optional<String> resolveAction(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        String found = null;
        int count = 0;
        if (ToolItemStateAdapter.supportsAction(stack, WRENCH)) { count++; found = WRENCH; }
        if (ToolItemStateAdapter.supportsAction(stack, CUTTER)) { count++; found = CUTTER; }
        if (ToolItemStateAdapter.supportsAction(stack, SCREWDRIVER)) { count++; found = SCREWDRIVER; }
        if (ToolItemStateAdapter.supportsAction(stack, MONKEYWRENCH)) { count++; found = MONKEYWRENCH; }
        if (ToolItemStateAdapter.supportsAction(stack, KNIFE)) { count++; found = KNIFE; }
        if (ToolItemStateAdapter.supportsAction(stack, MAGNIFYINGGLASS)) { count++; found = MAGNIFYINGGLASS; }
        return count == 1 ? Optional.ofNullable(found) : Optional.empty();
    }
}
