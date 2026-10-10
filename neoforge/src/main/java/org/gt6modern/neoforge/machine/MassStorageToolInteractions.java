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
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterMode;
import org.gt6modern.core.attachment.covers.ShutterMode;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.machine.storage.MassStorageCoverToolRouting;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.AttachmentFaceCoordinates;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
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
    private static final String PINCERS = "pincers";
    private static final String SOFTHAMMER = "softhammer";

    private MassStorageToolInteractions() { }

    public static boolean supportsT1(ItemStack stack) {
        return resolveAction(stack).isPresent();
    }

    /**
     * Returns whether {@code player} may use an ordinary controller cover on {@code machine}.
     * Requires a mass storage, storage-use permission, and an active removal object that has not
     * been consumed; does not consider tool busy state and has no side effects.
     */
    public static boolean canUseControllerCover(MachineBlockEntity machine, Player player) {
        return machine.massStorage() != null
                && machine.canUseStorage(player)
                && machine.massStorageRemoval() != null
                && !machine.massStorageRemoval().removed();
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

        // 2. A cover on the clicked face owns the click unless the routing table hands it back to the host.
        Direction clicked = hit.getDirection();
        var attachmentSide = AttachmentDirections.attachmentSide(clicked);
        var existingCover = machine.attachments().attachment(attachmentSide).orElse(null);
        MassStorageCoverToolRouting.Route coverRoute;
        Direction effectiveHostSide = clicked;
        if (existingCover != null
            && org.gt6modern.core.attachment.covers.CoverControllerBehavior.ID.equals(existingCover.id())) {
            Vec3 raw = hit.getLocation();
            Direction selected = SensorPanelInteractions.wrenchTarget(clicked,
                raw.x - pos.getX(), raw.y - pos.getY(), raw.z - pos.getZ());
            if (selected == null) {
                return ItemInteractionResult.SUCCESS;
            }
            var selectedSide = AttachmentDirections.attachmentSide(selected);
            var selectedCover = machine.attachments().attachment(selectedSide).orElse(null);
            MassStorageCoverToolRouting.Selection selection = MassStorageCoverToolRouting.controllerRoute(
                attachmentSide, attachmentSide, selectedSide,
                selectedCover == null ? null : selectedCover.id(), tool);
            if (selection.route() == MassStorageCoverToolRouting.Route.BLOCKED) {
                return ItemInteractionResult.SUCCESS;
            }
            attachmentSide = selection.coverSide();
            effectiveHostSide = AttachmentDirections.direction(selection.hostSide());
            existingCover = machine.attachments().attachment(attachmentSide).orElse(null);
            coverRoute = selection.route();
        } else {
            coverRoute = MassStorageCoverToolRouting.route(
                existingCover == null ? null : existingCover.id(), tool);
            if (coverRoute == MassStorageCoverToolRouting.Route.BLOCKED) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }
        if (coverRoute != MassStorageCoverToolRouting.Route.HOST) {
            boolean emitterServerSide = !level.isClientSide;
            if (!emitterServerSide) {
                return ItemInteractionResult.SUCCESS;
            }
            // server permission / removal / tool-busy preconditions before any Mass mode checks
            if (!machine.canUseStorage(player) || !storage.canUseTools() || machine.massStorageRemoval() == null
                || machine.massStorageRemoval().removed()) {
                return ItemInteractionResult.FAIL;
            }
            String emitterTool;
            switch (coverRoute) {
                case EMITTER_CUTTER, PROGRESS_CUTTER -> emitterTool = CUTTER;
                case EMITTER_MAGNIFIER, PROGRESS_MAGNIFIER -> emitterTool = MAGNIFYINGGLASS;
                case PROGRESS_SCREWDRIVER, CONTROLLER_SCREWDRIVER -> emitterTool = SCREWDRIVER;
                case CONTROLLER_MAGNIFIER -> emitterTool = MAGNIFYINGGLASS;
                case ITEM_FILTER_SCREWDRIVER -> emitterTool = SCREWDRIVER;
                case ITEM_FILTER_SOFTHAMMER -> emitterTool = SOFTHAMMER;
                case ITEM_FILTER_MAGNIFIER -> emitterTool = MAGNIFYINGGLASS;
                case SHUTTER_SCREWDRIVER -> emitterTool = SCREWDRIVER;
                case SHUTTER_MAGNIFIER -> emitterTool = MAGNIFYINGGLASS;
                default -> {
                    return ItemInteractionResult.FAIL;
                }
            }
            long emitterWork = coverRoute.workCost();
            boolean emitterCreative = player.isCreative();
            var emitterPrepared = Optional.<org.gt6modern.core.machine.tool.ToolItemState>empty();
            if (!emitterCreative) {
                emitterPrepared = ToolItemStateAdapter.prepareUse(live, emitterTool, emitterWork, level.random);
                if (emitterPrepared.isEmpty()) {
                    return ItemInteractionResult.FAIL;
                }
            }
            AttachmentFaceCoordinates.Cell cell = AttachmentFaceCoordinates.fromHit(clicked, pos, hit);
            switch (coverRoute) {
                case EMITTER_CUTTER -> {
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.tool(
                            RedstoneEmitterCoverBehavior.CUTTER_TOOL,
                            cell.u(),
                            cell.v(),
                            player.isShiftKeyDown())
                    );
                    if (result.handled()) {
                        boolean strong = Gt6Attachments.REDSTONE_EMITTER.strong(result.attachment());
                        player.displayClientMessage(Component.translatable(strong
                            ? "message.gt6modern.cover.redstone_emitter.output_strong"
                            : "message.gt6modern.cover.redstone_emitter.output_weak"), true);
                    }
                }
                case EMITTER_MAGNIFIER -> {
                    if (existingCover != null) {
                        boolean strong = Gt6Attachments.REDSTONE_EMITTER.strong(existingCover);
                        player.displayClientMessage(Component.translatable(strong
                            ? "message.gt6modern.cover.redstone_emitter.output_strong"
                            : "message.gt6modern.cover.redstone_emitter.output_weak"), true);
                    }
                }
                case PROGRESS_CUTTER, PROGRESS_SCREWDRIVER -> {
                    boolean cutter = coverRoute == MassStorageCoverToolRouting.Route.PROGRESS_CUTTER;
                    org.gt6modern.core.registry.NamespacedId toolId = cutter
                        ? new org.gt6modern.core.registry.NamespacedId("gt6modern", "cutter")
                        : new org.gt6modern.core.registry.NamespacedId("gt6modern", "screwdriver");
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.tool(
                            toolId,
                            cell.u(),
                            cell.v(),
                            player.isShiftKeyDown())
                    );
                    if (result.handled()) {
                        if (cutter) {
                            boolean strong = ((org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(result.attachment().id())).strong(result.attachment());
                            player.displayClientMessage(Component.translatable(strong
                                ? "message.gt6modern.cover.redstone_emitter.output_strong"
                                : "message.gt6modern.cover.redstone_emitter.output_weak"), true);
                        } else {
                            boolean inverted = ((org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(result.attachment().id())).inverted(result.attachment());
                            player.displayClientMessage(Component.translatable(inverted
                                ? "message.gt6modern.cover.progress_scale.scales_down"
                                : "message.gt6modern.cover.progress_scale.scales_up"), true);
                        }
                    }
                    if (!result.handled()) {
                        return ItemInteractionResult.FAIL;
                    }
                }
                case CONTROLLER_SCREWDRIVER -> {
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.use(cell.u(), cell.v(), player.isShiftKeyDown()));
                    if (!result.handled()) {
                        return ItemInteractionResult.FAIL;
                    }
                    machine.attachments().refreshHostState(s -> {
                        Direction d = AttachmentDirections.direction(s);
                        return level.getSignal(pos.relative(d), d);
                    });
                    boolean on = org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER
                        .mode(result.attachment()) == org.gt6modern.core.attachment.covers.CoverControllerMode.INPUT_ON;
                    player.displayClientMessage(Component.translatable(on
                        ? "message.gt6modern.cover.cover_controller.work_input_on"
                        : "message.gt6modern.cover.cover_controller.work_input_off"), true);
                }
                case CONTROLLER_MAGNIFIER -> {
                    boolean on = org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER
                        .mode(existingCover) == org.gt6modern.core.attachment.covers.CoverControllerMode.INPUT_ON;
                    player.displayClientMessage(Component.translatable(on
                        ? "message.gt6modern.cover.cover_controller.work_input_on"
                        : "message.gt6modern.cover.cover_controller.work_input_off"), true);
                }
                case PROGRESS_MAGNIFIER -> {
                    if (existingCover != null) {
                        var behavior = Gt6Attachments.REGISTRY.require(existingCover.id());
                        if (behavior instanceof org.gt6modern.core.attachment.CatalogAttachmentBehavior catalog
                            && catalog.isProgressScale()) {
                            boolean strong = catalog.strong(existingCover);
                            player.displayClientMessage(Component.translatable(strong
                                ? "message.gt6modern.cover.redstone_emitter.output_strong"
                                : "message.gt6modern.cover.redstone_emitter.output_weak"), true);
                            boolean inverted = catalog.inverted(existingCover);
                            player.displayClientMessage(Component.translatable(inverted
                                ? "message.gt6modern.cover.progress_scale.scales_down"
                                : "message.gt6modern.cover.progress_scale.scales_up"), true);
                        }
                    }
                }
                case ITEM_FILTER_SCREWDRIVER -> {
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.use(cell.u(), cell.v(), player.isShiftKeyDown()));
                    if (!result.handled()) {
                        return ItemInteractionResult.FAIL;
                    }
                    boolean whitelist = Gt6Attachments.ITEM_FILTER.mode(result.attachment())
                        == ResourceFilterMode.WHITELIST;
                    player.displayClientMessage(Component.translatable(whitelist
                        ? "message.gt6modern.cover.filter.mode_whitelist"
                        : "message.gt6modern.cover.filter.mode_blacklist"), true);
                }
                case ITEM_FILTER_SOFTHAMMER -> {
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.tool(
                            ResourceFilterCoverBehavior.RESET_TOOL,
                            cell.u(),
                            cell.v(),
                            player.isShiftKeyDown())
                    );
                    if (!result.handled()) {
                        return ItemInteractionResult.FAIL;
                    }
                    player.displayClientMessage(Component.translatable(
                        "message.gt6modern.cover.filter.cleared"), true);
                }
                case ITEM_FILTER_MAGNIFIER -> {
                    if (existingCover != null) {
                        boolean whitelist = Gt6Attachments.ITEM_FILTER.mode(existingCover)
                            == ResourceFilterMode.WHITELIST;
                        player.displayClientMessage(Component.translatable(whitelist
                            ? "message.gt6modern.cover.filter.mode_whitelist"
                            : "message.gt6modern.cover.filter.mode_blacklist"), false);
                        java.util.Optional<org.gt6modern.core.registry.NamespacedId> filterId =
                            Gt6Attachments.ITEM_FILTER.filterId(existingCover);
                        player.displayClientMessage(Component.translatable(filterId.isPresent()
                            ? "message.gt6modern.cover.item_filter.target"
                            : "message.gt6modern.cover.filter.empty",
                            filterId.map(org.gt6modern.core.registry.NamespacedId::toString).orElse("")), false);
                    }
                }
                case SHUTTER_SCREWDRIVER -> {
                    AttachmentInteractionResult result = machine.attachments().interact(
                        attachmentSide,
                        AttachmentInteraction.use(cell.u(), cell.v(), player.isShiftKeyDown()));
                    if (!result.handled()) {
                        return ItemInteractionResult.FAIL;
                    }
                    boolean normal = Gt6Attachments.SHUTTER.mode(result.attachment())
                        == ShutterMode.NORMAL;
                    player.displayClientMessage(Component.translatable(normal
                        ? "message.gt6modern.cover.shutter.mode_normal"
                        : "message.gt6modern.cover.shutter.mode_inverted"), true);
                }
                case SHUTTER_MAGNIFIER -> {
                    if (existingCover != null) {
                        boolean normal = Gt6Attachments.SHUTTER.mode(existingCover)
                            == ShutterMode.NORMAL;
                        player.displayClientMessage(Component.translatable(normal
                            ? "message.gt6modern.cover.shutter.mode_normal"
                            : "message.gt6modern.cover.shutter.mode_inverted"), false);
                    }
                }
                default -> {
                    return ItemInteractionResult.FAIL;
                }
            }
            if (!emitterCreative) {
                ToolItemStateAdapter.write(live, emitterPrepared.get());
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
                player.inventoryMenu.broadcastChanges();
            }
            return ItemInteractionResult.SUCCESS;
        }

        // 3. Wrench: derive target before any mutation or cost.
        Direction target = null;
        if (tool.equals(WRENCH)) {
            Vec3 raw = hit.getLocation();
            target = SensorPanelInteractions.wrenchTarget(effectiveHostSide, raw.x - pos.getX(),
                raw.y - pos.getY(), raw.z - pos.getZ());
            if (target == null || !target.getAxis().isHorizontal()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }

        boolean server = !level.isClientSide;
        if (!server) {
            return ItemInteractionResult.SUCCESS;
        }

        // 4. Server: permission and removal precondition before cost.
        if (!machine.canUseStorage(player) || !storage.canUseTools() || machine.massStorageRemoval() == null
            || machine.massStorageRemoval().removed()) {
            return ItemInteractionResult.FAIL;
        }

        // 5. Sealed-gated tools and preconditions.
        int mode = storage.mode();
        boolean sealed = (mode & MassStorageState.MODE_SEALED) != 0;
        if (tool.equals(KNIFE) && !sealed) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if ((tool.equals(PINCERS) || tool.equals(SOFTHAMMER)) && sealed) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (tool.equals(SOFTHAMMER) && storage.filterStack().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 6. Cost validation exactly once, before any mutation.
        long work;
        if (tool.equals(KNIFE)) {
            work = 1000L;
        } else if (tool.equals(MAGNIFYINGGLASS)) {
            work = 1L;
        } else if (tool.equals(PINCERS)) {
            work = storage.partialUnits() > 0 ? 10L : 1L;
        } else if (tool.equals(SOFTHAMMER)) {
            work = 2000L;
        } else {
            work = 10000L;
        }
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
            case PINCERS -> {
                Direction front = state.getValue(HorizontalDirectionalBlock.FACING);
                Vec3 drop = new Vec3(pos.getX() + front.getStepX(), pos.getY(), pos.getZ() + front.getStepZ());
                storage.usePincers(remaining -> {
                    ItemStack copy = remaining.copy();
                    int offerCount = copy.getCount();
                    copy = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(new net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper(player.getInventory()), copy, false);
                    int accepted = offerCount - copy.getCount();
                    if (!copy.isEmpty()) {
                        accepted += spawnToolItems(level, drop, copy, false);
                    }
                    return accepted;
                });
            }
            case SOFTHAMMER -> {
                Direction front = state.getValue(HorizontalDirectionalBlock.FACING);
                Vec3 wholeDrop = new Vec3(pos.getX() + front.getStepX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + front.getStepZ() + 0.5);
                Vec3 partialDrop = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                storage.useSoftHammer(
                    whole -> spawnToolItems(level, wholeDrop, whole, true),
                    partial -> spawnToolItems(level, partialDrop, partial, false));
            }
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

    private static int spawnToolItems(Level level, Vec3 drop, ItemStack stack, boolean stationary) {
        if (stack.isEmpty()) {
            return 0;
        }
        ItemStack copy = stack.copy();
        net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
            level, drop.x, drop.y, drop.z, copy);
        if (stationary) {
            entity.setDeltaMovement(Vec3.ZERO);
        }
        return level.addFreshEntity(entity) ? copy.getCount() : 0;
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
        if (ToolItemStateAdapter.supportsAction(stack, PINCERS)) { count++; found = PINCERS; }
        if (ToolItemStateAdapter.supportsAction(stack, SOFTHAMMER)) { count++; found = SOFTHAMMER; }
        return count == 1 ? Optional.ofNullable(found) : Optional.empty();
    }
}
