// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Containers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.SelectorAttachmentLogic;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.attachment.covers.FluidFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerMode;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterMode;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterMode;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Server-authoritative placement, configuration and removal for pipe attachments. */
public final class SideAttachmentInteractions {
    private SideAttachmentInteractions() {
    }

    public static ItemInteractionResult useItemOn(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof SideAttachmentHost host)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && blockEntity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity safeHost
                && (safeHost.mechanicalSafe() != null && !safeHost.mechanicalSafe().allowInteraction(player)
                    || safeHost.keyLockedSafe() != null && !safeHost.keyLockedSafe().allowInteraction(player))) {
            return ItemInteractionResult.FAIL;
        }
        Direction direction = hit.getDirection();
        AttachmentSide side = AttachmentDirections.attachmentSide(direction);
        SideAttachmentComponent component = host.attachments();
        SideAttachment installed = component.attachment(side).orElse(null);
        AttachmentFaceCoordinates.Cell cell = AttachmentFaceCoordinates.fromHit(
            direction,
            pos,
            hit
        );

        if (installed != null) {
            if (blockEntity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity machine
                    && machine.massStorage() != null
                    && CoverControllerBehavior.ID.equals(installed.id())) {
                if (stack.isEmpty()
                        || org.gt6modern.neoforge.machine.MassStorageToolInteractions.supportsT1(stack)) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                if (level.isClientSide()) {
                    return ItemInteractionResult.SUCCESS;
                }
                if (!org.gt6modern.neoforge.machine.MassStorageToolInteractions.canUseControllerCover(machine, player)) {
                    return ItemInteractionResult.FAIL;
                }
                Direction target = org.gt6modern.neoforge.machine.SensorPanelInteractions.wrenchTarget(
                        direction,
                        hit.getLocation().x - pos.getX(),
                        hit.getLocation().y - pos.getY(),
                        hit.getLocation().z - pos.getZ());
                if (target == null || target == direction) {
                    return ItemInteractionResult.SUCCESS;
                }
                AttachmentSide targetSide = AttachmentDirections.attachmentSide(target);
                SideAttachment targetCover = component.attachment(targetSide).orElse(null);
                if (targetCover == null || !ItemFilterCoverBehavior.ID.equals(targetCover.id())) {
                    return ItemInteractionResult.SUCCESS;
                }
                if (Gt6Attachments.ITEM_FILTER.filterId(targetCover).isPresent()) {
                    return ItemInteractionResult.SUCCESS;
                }
                var result = component.interact(
                        targetSide,
                        AttachmentInteraction.configure(
                                AttachmentResourceIds.item(stack),
                                cell.u(),
                                cell.v(),
                                player.isShiftKeyDown()));
                if (!result.handled()) {
                    return ItemInteractionResult.FAIL;
                }
                message(player, "message.gt6modern.cover.item_filter.configured", stack.getHoverName());
                level.playSound(
                        null,
                        pos,
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                        net.minecraft.sounds.SoundSource.BLOCKS,
                        1.0F,
                        1.0F);
                return ItemInteractionResult.SUCCESS;
            }
            return interactWithInstalled(
                stack,
                level,
                pos,
                player,
                side,
                cell,
                component,
                installed,
                host
            );
        }

        AttachmentBehavior behavior = behaviorForItem(stack);
        if (behavior == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!compatibleHost(behavior.id(), blockEntity) || !host.canInstallAttachment(side)) {
            if (!level.isClientSide) {
                message(player, "message.gt6modern.cover.incompatible_host");
            }
            return ItemInteractionResult.SUCCESS;
        }
        if (ItemFilterCoverBehavior.ID.equals(behavior.id())
            && bothSidesAreItemPipeHosts(host, level, pos, direction)) {
            if (!level.isClientSide) {
                message(player, "message.gt6modern.cover.item_filter.pipe_face_blocked");
            }
            return ItemInteractionResult.SUCCESS;
        }
        boolean selector = Gt6Attachments.CATALOG.get(behavior.id())
            .filter(SelectorAttachmentLogic::supports)
            .isPresent();
        if (selector && (player.isSpectator()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, direction, stack))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            SideAttachment initial = behavior.defaultAttachment();
            if (stack.is(Gt6Items.SELECTOR_TAG.get())) {
                int mode = stack.getOrDefault(
                    Gt6DataComponents.SELECTOR_CONFIGURATION.get(),
                    0
                );
                if (mode < 0 || mode > 15) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                initial = initial.withState(initial.state().with("mode", Integer.toString(mode)));
                behavior.validate(initial);
            } else if (behavior instanceof CatalogAttachmentBehavior catalogBehavior
                    && (blockEntity instanceof BrassItemPipeBlockEntity
                        || blockEntity instanceof BronzeFluidPipeBlockEntity)) {
                initial = catalogBehavior.withOutward(initial, false);
            }
            component.install(side, initial);
            if (selector) {
                SignalGetter view = CatalogTransportBlockEntity.loadedSignalView(level);
                component.selectorPlaced(side, host, s -> {
                    Direction physical = AttachmentDirections.direction(s);
                    return view.getSignal(pos.relative(physical), physical);
                });
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            message(player, attachedMessage(behavior.id()));
        }
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult interactWithInstalled(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        AttachmentSide side,
        AttachmentFaceCoordinates.Cell cell,
        SideAttachmentComponent component,
        SideAttachment installed,
        SideAttachmentHost host
    ) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()) {
            if (ToolItemStateAdapter.supportsAction(stack, "crowbar")) {
                if (level.isClientSide) return ItemInteractionResult.SUCCESS;
                if (!lockerHost.canUseStorage(player) || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), stack)) return ItemInteractionResult.FAIL;
                var paid = ToolItemStateAdapter.prepareUse(stack, "crowbar", 10000, level.random);
                if (paid.isEmpty()) return ItemInteractionResult.FAIL;
                if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
                ToolItemStateAdapter.write(stack, paid.get());
                ItemStack returned = returnedCover(installed);
                if (!player.addItem(returned)) player.drop(returned, false);
                player.getInventory().setChanged();
                return ItemInteractionResult.SUCCESS;
            }
            if (runningDetector(installed)) {
                return interactWithLockerDetector(stack, level, pos, player, side, component, installed, lockerHost);
            }
            if (incompatibleLockerController(installed.id())) {
                return ItemInteractionResult.SUCCESS; // Preserve paid legacy cover for recovery, never configure it.
            }
        }

        if (component.isSelector(side)) {
            return interactWithSelector(
                stack,
                level,
                pos,
                player,
                side,
                cell,
                component,
                installed,
                host
            );
        }

        if (isMachineController(installed)) {
            return interactWithMachineController(
                stack,
                level,
                pos,
                player,
                side,
                cell,
                component,
                installed
            );
        }

        if (stack.is(Items.SHEARS)
            && (RedstoneEmitterCoverBehavior.ID.equals(installed.id())
                || isFilter(installed.id()))) {
            if (!level.isClientSide) {
                var result = component.interact(
                    side,
                    AttachmentInteraction.tool(
                        RedstoneEmitterCoverBehavior.ID.equals(installed.id())
                            ? RedstoneEmitterCoverBehavior.CUTTER_TOOL
                            : ResourceFilterCoverBehavior.RESET_TOOL,
                        cell.u(),
                        cell.v(),
                        player.isShiftKeyDown()
                    )
                );
                if (result.handled()) {
                    if (RedstoneEmitterCoverBehavior.ID.equals(installed.id())) {
                        boolean strong = Gt6Attachments.REDSTONE_EMITTER.strong(
                            result.attachment()
                        );
                        message(
                            player,
                            strong
                                ? "message.gt6modern.cover.redstone_emitter.output_strong"
                                : "message.gt6modern.cover.redstone_emitter.output_weak"
                        );
                    } else {
                        message(player, "message.gt6modern.cover.filter.cleared");
                    }
                }
            }
            return ItemInteractionResult.SUCCESS;
        }

        if (ItemFilterCoverBehavior.ID.equals(installed.id())) {
            if (!level.isClientSide) {
                component.interact(
                    side,
                    AttachmentInteraction.configure(
                        AttachmentResourceIds.item(stack),
                        cell.u(),
                        cell.v(),
                        player.isShiftKeyDown()
                    )
                );
                message(
                    player,
                    "message.gt6modern.cover.item_filter.configured",
                    stack.getHoverName()
                );
            }
            return ItemInteractionResult.SUCCESS;
        }

        if (FluidFilterCoverBehavior.ID.equals(installed.id())) {
            FluidStack fluid = FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
            if (fluid.isEmpty()) {
                if (behaviorForItem(stack) != null) {
                    if (!level.isClientSide) {
                        message(player, "message.gt6modern.cover.side_occupied");
                    }
                    return ItemInteractionResult.SUCCESS;
                }
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                component.interact(
                    side,
                    AttachmentInteraction.configure(
                        AttachmentResourceIds.fluid(fluid),
                        cell.u(),
                        cell.v(),
                        player.isShiftKeyDown()
                    )
                );
                message(
                    player,
                    "message.gt6modern.cover.fluid_filter.configured",
                    fluid.getHoverName()
                );
            }
            return ItemInteractionResult.SUCCESS;
        }

        if (behaviorForItem(stack) != null) {
            if (!level.isClientSide) {
                message(player, "message.gt6modern.cover.side_occupied");
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean runningDetector(SideAttachment attachment) {
        return Gt6Attachments.CATALOG.get(attachment.id()).filter(SideAttachmentComponent::isLockerRunningDetector).isPresent();
    }

    private static boolean incompatibleLockerController(AttachmentId id) {
        return Gt6Attachments.CATALOG.get(id).map(definition -> definition.legacyClass().startsWith("CoverController")
            && !definition.legacyClass().equals("CoverControllerCovers")).orElse(false);
    }

    private static ItemInteractionResult interactWithLockerDetector(ItemStack stack, Level level, BlockPos pos,
            Player player, AttachmentSide side, SideAttachmentComponent component, SideAttachment installed,
            org.gt6modern.neoforge.machine.MachineBlockEntity host) {
        String action = ToolItemStateAdapter.supportsAction(stack, "cutter") ? "cutter"
            : ToolItemStateAdapter.supportsAction(stack, "screwdriver") ? "screwdriver"
            : ToolItemStateAdapter.supportsAction(stack, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!host.canUseStorage(player) || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), stack)) return ItemInteractionResult.FAIL;
        var paid = ToolItemStateAdapter.prepareUse(stack, action, action.equals("magnifyingglass") ? 1 : 1000, level.random);
        if (paid.isEmpty() || !component.configureLockerRunningDetector(side, action)) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(stack, paid.get());
        player.getInventory().setChanged();
        SideAttachment current = component.attachment(side).orElseThrow();
        var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(current.id());
        if (!action.equals("screwdriver")) message(player, behavior.strong(current)
            ? "message.gt6modern.cover.redstone_emitter.output_strong" : "message.gt6modern.cover.redstone_emitter.output_weak");
        if (!action.equals("cutter")) message(player, behavior.inverted(current)
            ? "message.gt6modern.cover.running_detector.when_false" : "message.gt6modern.cover.running_detector.when_true");
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult interactWithSelector(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        AttachmentSide side,
        AttachmentFaceCoordinates.Cell cell,
        SideAttachmentComponent component,
        SideAttachment installed,
        SideAttachmentHost host
    ) {
        AttachmentCatalogEntry definition = Gt6Attachments.CATALOG.get(installed.id()).orElse(null);
        if (definition == null || !"CoverSelectorButtonPanel".equals(definition.legacyClass())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (ToolItemStateAdapter.supportsAction(stack, "screwdriver")) {
            return interactWithSelectorTool(
                stack,
                level,
                pos,
                player,
                side,
                cell,
                component,
                installed,
                host,
                false
            );
        }
        if (ToolItemStateAdapter.supportsAction(stack, "chisel")) {
            return interactWithSelectorTool(
                stack,
                level,
                pos,
                player,
                side,
                cell,
                component,
                installed,
                host,
                true
            );
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static ItemInteractionResult interactWithSelectorTool(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        AttachmentSide side,
        AttachmentFaceCoordinates.Cell cell,
        SideAttachmentComponent component,
        SideAttachment installed,
        SideAttachmentHost host,
        boolean designTool
    ) {
        NamespacedId tool = designTool
            ? NamespacedId.parse("gt6modern:chisel")
            : NamespacedId.parse("gt6modern:screwdriver");
        if (!ToolItemStateAdapter.supportsAction(stack, tool.path())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (player.isSpectator()
            || !level.mayInteract(player, pos)
            || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        long sourceFee = designTool ? 100L : 10000L;
        var prepared = ToolItemStateAdapter.prepareUse(
            stack,
            tool.path(),
            sourceFee,
            level.random
        );
        if (prepared.isEmpty()) {
            return ItemInteractionResult.SUCCESS;
        }
        var result = component.interactSelector(
            side,
            AttachmentInteraction.tool(
                tool,
                cell.u(),
                cell.v(),
                player.isShiftKeyDown()
            ),
            host
        );
        if (result.handled()) {
            ToolItemStateAdapter.write(stack, prepared.get());
            player.getInventory().setChanged();
            if (!designTool) {
                SideAttachment updated = result.attachment();
                boolean reset = SelectorAttachmentLogic.buttonValue(updated) > 0;
                message(
                    player,
                    reset
                        ? "message.gt6modern.cover.selector.reset_enabled"
                        : "message.gt6modern.cover.selector.reset_disabled"
                );
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    /**
     * True only for the genuine Redstone Machine Switch, identified by its catalog
     * legacy class. The Cover Controller ({@code CoverControllerBehavior.ID}) must never
     * be routed through the screwdriver tool path.
     */
    private static boolean isMachineController(SideAttachment installed) {
        return Gt6Attachments.CATALOG.get(installed.id())
            .filter(definition -> "CoverControllerRedstone".equals(definition.legacyClass()))
            .isPresent();
    }

    private static ItemInteractionResult interactWithMachineController(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        AttachmentSide side,
        AttachmentFaceCoordinates.Cell cell,
        SideAttachmentComponent component,
        SideAttachment installed
    ) {
        if (!ToolItemStateAdapter.supportsAction(
                stack,
                CatalogAttachmentBehavior.SCREWDRIVER_TOOL.path()
            )) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (player.isSpectator()
            || !level.mayInteract(player, pos)
            || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        var prepared = ToolItemStateAdapter.prepareUse(
            stack,
            CatalogAttachmentBehavior.SCREWDRIVER_TOOL.path(),
            1000L,
            level.random
        );
        if (prepared.isEmpty()) {
            return ItemInteractionResult.SUCCESS;
        }
        var result = component.interact(
            side,
            AttachmentInteraction.tool(
                CatalogAttachmentBehavior.SCREWDRIVER_TOOL,
                cell.u(),
                cell.v(),
                player.isShiftKeyDown()
            )
        );
        if (result.handled()) {
            ToolItemStateAdapter.write(stack, prepared.get());
            player.getInventory().setChanged();
            boolean inverted = ((CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(
                result.attachment().id()
            )).inverted(result.attachment());
            message(
                player,
                inverted
                    ? "message.gt6modern.cover.machine_controller.off"
                    : "message.gt6modern.cover.machine_controller.on"
            );
        }
        return ItemInteractionResult.SUCCESS;
    }

    public static InteractionResult useWithoutItem(
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        SideAttachmentHost host = host(level, pos);
        if (host == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity safeHost
                && (safeHost.mechanicalSafe() != null && !safeHost.mechanicalSafe().allowInteraction(player)
                    || safeHost.keyLockedSafe() != null && !safeHost.keyLockedSafe().allowInteraction(player))) {
            return InteractionResult.FAIL;
        }
        Direction direction = hit.getDirection();
        AttachmentSide side = AttachmentDirections.attachmentSide(direction);
        SideAttachmentComponent component = host.attachments();
        SideAttachment installed = component.attachment(side).orElse(null);
        if (installed == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        boolean selector = component.isSelector(side);
        if (selector && (player.isSpectator()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), ItemStack.EMPTY))) {
            return InteractionResult.PASS;
        }
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()
                && runningDetector(installed)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            component.remove(side);
            if (selector) {
                component.consumeSelectorRemoval(host);
            }
            ItemStack returned = returnedCover(installed);
            if (!player.addItem(returned)) {
                player.drop(returned, false);
            }
            message(player, removedMessage(installed.id()));
            return InteractionResult.SUCCESS;
        }

        if (level.getBlockEntity(pos) instanceof org.gt6modern.neoforge.machine.MachineBlockEntity machine
                && machine.massStorage() != null
                && org.gt6modern.core.attachment.covers.CoverControllerBehavior.ID.equals(installed.id())) {
            return InteractionResult.SUCCESS;
        }

        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()
                && incompatibleLockerController(installed.id())) return InteractionResult.SUCCESS;
        AttachmentFaceCoordinates.Cell cell = AttachmentFaceCoordinates.fromHit(
            direction,
            pos,
            hit
        );
        if (selector) {
            component.interactSelector(
                side,
                AttachmentInteraction.use(cell.u(), cell.v(), false),
                host
            );
            return InteractionResult.SUCCESS;
        }
        var result = component.interact(
            side,
            AttachmentInteraction.use(cell.u(), cell.v(), false)
        );
        if (result.handled()) {
            if (RedstoneEmitterCoverBehavior.ID.equals(result.attachment().id())) {
                message(
                    player,
                    "message.gt6modern.cover.redstone_emitter.signal",
                    Gt6Attachments.REDSTONE_EMITTER.signal(result.attachment())
                );
            } else if (isFilter(result.attachment().id())) {
                ResourceFilterMode mode = filterBehavior(result.attachment().id())
                    .mode(result.attachment());
                message(
                    player,
                    mode == ResourceFilterMode.WHITELIST
                        ? "message.gt6modern.cover.filter.mode_whitelist"
                        : "message.gt6modern.cover.filter.mode_blacklist"
                );
            } else if (CoverControllerBehavior.ID.equals(result.attachment().id())) {
                CoverControllerMode mode = Gt6Attachments.COVER_CONTROLLER.mode(
                    result.attachment()
                );
                message(
                    player,
                    mode == CoverControllerMode.INPUT_ON
                        ? "message.gt6modern.cover.cover_controller.work_input_on"
                        : "message.gt6modern.cover.cover_controller.work_input_off"
                );
            } else if (ShutterCoverBehavior.ID.equals(result.attachment().id())) {
                ShutterMode mode = Gt6Attachments.SHUTTER.mode(result.attachment());
                message(
                    player,
                    mode == ShutterMode.NORMAL
                        ? "message.gt6modern.cover.shutter.mode_normal"
                        : "message.gt6modern.cover.shutter.mode_inverted"
                );
            } else if (Gt6Attachments.REGISTRY.require(result.attachment().id())
                    instanceof CatalogAttachmentBehavior catalogBehavior) {
                message(
                    player,
                    catalogBehavior.outward(result.attachment())
                        ? "message.gt6modern.cover.catalog.mode_outward"
                        : "message.gt6modern.cover.catalog.mode_inward"
                );
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Installed-cover conservation for true block removal. Server side only.
     * Drains every installed attachment first so a repeated call or a stale
     * component cannot drop the same cover twice, then spawns each returned
     * cover exactly once.
     */
    public static void dropCovers(
        Level level,
        BlockPos pos,
        SideAttachmentComponent component
    ) {
        if (level.isClientSide) {
            return;
        }
        List<ItemStack> drops = new ArrayList<>();
        for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = component.attachment(side).orElse(null);
            if (installed == null) {
                continue;
            }
            ItemStack returned = returnedCover(installed);
            component.remove(side);
            drops.add(returned);
        }
        for (ItemStack stack : drops) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    // Minecraft redstone neighbour queries pass the consumer-to-source direction (the direction
    // from the querying block toward this emitter), which is the opposite of the physical cover
    // output face. Reverse it exactly once here to resolve the cover's physical attachment side.
    public static int weakSignal(net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction queryDirection) {
        SideAttachmentHost host = host(level, pos);
        if (host == null) {
            return 0;
        }
        Direction coverSide = queryDirection.getOpposite();
        SideAttachment attachment = host.attachments()
            .attachment(AttachmentDirections.attachmentSide(coverSide))
            .orElse(null);
        if (attachment == null) {
            return 0;
        }
        if (RedstoneEmitterCoverBehavior.ID.equals(attachment.id())) {
            return Gt6Attachments.REDSTONE_EMITTER.weakSignal(attachment);
        }
        AttachmentBehavior behavior = Gt6Attachments.REGISTRY.require(attachment.id());
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()
                && runningDetector(attachment) && behavior instanceof CatalogAttachmentBehavior detector) {
            return detector.progressScaleWeakSignal(attachment);
        }
        return behavior instanceof CatalogAttachmentBehavior catalog
                && catalog.isProgressScale()
            ? catalog.progressScaleWeakSignal(attachment)
            : 0;
    }

    // Minecraft redstone neighbour queries pass the consumer-to-source direction (the direction
    // from the querying block toward this emitter), which is the opposite of the physical cover
    // output face. Reverse it exactly once here to resolve the cover's physical attachment side.
    public static int strongSignal(net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction queryDirection) {
        SideAttachmentHost host = host(level, pos);
        if (host == null) {
            return 0;
        }
        Direction coverSide = queryDirection.getOpposite();
        SideAttachment attachment = host.attachments()
            .attachment(AttachmentDirections.attachmentSide(coverSide))
            .orElse(null);
        if (attachment == null) {
            return 0;
        }
        if (RedstoneEmitterCoverBehavior.ID.equals(attachment.id())) {
            return Gt6Attachments.REDSTONE_EMITTER.strongSignal(attachment);
        }
        AttachmentBehavior behavior = Gt6Attachments.REGISTRY.require(attachment.id());
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()
                && runningDetector(attachment) && behavior instanceof CatalogAttachmentBehavior detector) {
            return detector.progressScaleStrongSignal(attachment);
        }
        return behavior instanceof CatalogAttachmentBehavior catalog
                && catalog.isProgressScale()
            ? catalog.progressScaleStrongSignal(attachment)
            : 0;
    }

    static AttachmentBehavior behaviorForItem(ItemStack stack) {
        if (stack.is(Gt6Items.SELECTOR_TAG.get())) {
            int mode = stack.getOrDefault(
                Gt6DataComponents.SELECTOR_CONFIGURATION.get(),
                0
            );
            if (mode >= 0 && mode <= 15) {
                return Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("cover_selector_tag"));
            }
            return null;
        }
        if (stack.is(Gt6Items.REDSTONE_EMITTER_COVER.get())) {
            return Gt6Attachments.REDSTONE_EMITTER;
        }
        if (stack.is(Gt6Items.ITEM_FILTER_COVER.get())) {
            return Gt6Attachments.ITEM_FILTER;
        }
        if (stack.is(Gt6Items.FLUID_FILTER_COVER.get())) {
            return Gt6Attachments.FLUID_FILTER;
        }
        if (stack.is(Gt6Items.COVER_CONTROLLER.get())) {
            return Gt6Attachments.COVER_CONTROLLER;
        }
        if (stack.is(Gt6Items.SHUTTER_COVER.get())) {
            return Gt6Attachments.SHUTTER;
        }
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        AttachmentCatalogEntry definition = Gt6Attachments.CATALOG.byItem(
            NamespacedId.parse(itemId.toString())
        ).orElse(null);
        return definition == null ? null : Gt6Attachments.REGISTRY.require(definition.id());
    }

    private static boolean compatibleHost(AttachmentId id, BlockEntity blockEntity) {
        if (!(blockEntity instanceof SideAttachmentHost host)) {
            return false;
        }
        if (blockEntity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost
                && lockerHost.isMaterialLocker() && incompatibleLockerController(id)) return false;
        return Gt6Attachments.CATALOG.get(id)
            .map(definition -> host.supportsAttachment(definition.hostRequirement())
                && (!"CoverControllerRedstone".equals(definition.legacyClass())
                    || host.supportsMachineControl())
                && (definition.hostRequirement() != AttachmentHostRequirement.RUNNING_STATE
                    || !(blockEntity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity machine)
                    || machine.massStorage() == null
                    || "CoverControllerCovers".equals(definition.legacyClass())))
            .orElse(false);
    }

    private static boolean isFilter(AttachmentId id) {
        return ItemFilterCoverBehavior.ID.equals(id) || FluidFilterCoverBehavior.ID.equals(id);
    }

    private static ResourceFilterCoverBehavior filterBehavior(AttachmentId id) {
        if (ItemFilterCoverBehavior.ID.equals(id)) {
            return Gt6Attachments.ITEM_FILTER;
        }
        if (FluidFilterCoverBehavior.ID.equals(id)) {
            return Gt6Attachments.FLUID_FILTER;
        }
        throw new IllegalArgumentException("Not a resource filter: " + id);
    }

    public static ItemStack returnedCover(SideAttachment installed) {
        if (Gt6Attachments.CATALOG.get(installed.id())
                .filter(definition -> "CoverSelectorTag".equals(definition.legacyClass()))
                .isPresent()) {
            int mode = Integer.parseInt(installed.state().require("mode"));
            ItemStack stack = new ItemStack(Gt6Items.SELECTOR_TAG.get());
            stack.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), mode);
            return stack;
        }
        return returnedCover(installed.id());
    }

    private static ItemStack returnedCover(AttachmentId id) {
        Item item;
        if (RedstoneEmitterCoverBehavior.ID.equals(id)) {
            item = Gt6Items.REDSTONE_EMITTER_COVER.get();
        } else if (ItemFilterCoverBehavior.ID.equals(id)) {
            item = Gt6Items.ITEM_FILTER_COVER.get();
        } else if (FluidFilterCoverBehavior.ID.equals(id)) {
            item = Gt6Items.FLUID_FILTER_COVER.get();
        } else if (CoverControllerBehavior.ID.equals(id)) {
            item = Gt6Items.COVER_CONTROLLER.get();
        } else if (ShutterCoverBehavior.ID.equals(id)) {
            item = Gt6Items.SHUTTER_COVER.get();
        } else {
            NamespacedId itemId = Gt6Attachments.CATALOG.get(id)
                .flatMap(AttachmentCatalogEntry::itemId)
                .orElseThrow(() -> new IllegalArgumentException(
                    "No item for attachment: " + id
                ));
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                itemId.namespace(), itemId.path()
            );
            var supplier = Gt6Items.catalogStandaloneItems().get(location);
            if (supplier == null) {
                throw new IllegalArgumentException("Unregistered attachment item: " + itemId);
            }
            item = supplier.get();
        }
        return new ItemStack(item);
    }

    private static String attachedMessage(AttachmentId id) {
        return coverMessage(id, "attached");
    }

    private static String removedMessage(AttachmentId id) {
        return coverMessage(id, "removed");
    }

    private static String coverMessage(AttachmentId id, String action) {
        if (!isSpecialized(id)) {
            return "message.gt6modern.cover.catalog." + action;
        }
        return "message.gt6modern.cover." + id.value().path().replace("_cover", "")
            + '.' + action;
    }

    private static boolean isSpecialized(AttachmentId id) {
        return RedstoneEmitterCoverBehavior.ID.equals(id)
            || ItemFilterCoverBehavior.ID.equals(id)
            || FluidFilterCoverBehavior.ID.equals(id)
            || CoverControllerBehavior.ID.equals(id)
            || ShutterCoverBehavior.ID.equals(id);
    }

    private static SideAttachmentHost host(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof SideAttachmentHost host ? host : null;
    }

    private static boolean bothSidesAreItemPipeHosts(
        SideAttachmentHost host,
        Level level,
        BlockPos pos,
        Direction direction
    ) {
        if (!host.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE)) {
            return false;
        }
        BlockEntity neighbor = level.getBlockEntity(pos.relative(direction));
        return neighbor instanceof SideAttachmentHost neighborHost
            && neighborHost.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE);
    }

    private static void message(Player player, String key, Object... arguments) {
        player.displayClientMessage(Component.translatable(key, arguments), true);
    }
}
