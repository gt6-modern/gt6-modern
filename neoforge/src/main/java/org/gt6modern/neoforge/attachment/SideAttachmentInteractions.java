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
import org.gt6modern.core.attachment.ConveyorCoverProfile;
import org.gt6modern.core.attachment.RobotArmCoverProfile;
import org.gt6modern.core.attachment.RetrieverCoverProfile;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.core.attachment.PumpCoverProfile;
import org.gt6modern.core.attachment.VentCoverProfile;
import org.gt6modern.core.attachment.DrainCoverProfile;
import org.gt6modern.core.attachment.PressureValveCoverProfile;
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
        if (blockEntity instanceof CatalogTransportBlockEntity pipe && pipe.foam() != null && !pipe.foam().allows(player))
            return ItemInteractionResult.FAIL;
        if (unreadableRetriever(blockEntity) || PressureValveCoverHosts.unreadable(blockEntity)) return ItemInteractionResult.FAIL;
        var valveWrench = pressureValveWrench(stack, level, pos, player, hit, blockEntity);
        if (valveWrench != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return valveWrench;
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
            if (org.gt6modern.core.attachment.CraftingCoverState.isCrafting(installed.id())) {
                return CraftingCoverInteractions.use(stack, level, pos, player, hit, blockEntity, host, installed);
            }
            if (PressureValveCoverProfile.find(installed.id()).isPresent() && !validPressureValveHit(level, pos, hit))
                return ItemInteractionResult.FAIL;
            if ((ConveyorCoverProfile.find(installed.id()).isPresent() || PumpCoverProfile.find(installed.id()).isPresent()
                    || RobotArmCoverProfile.find(installed.id()).isPresent() || RetrieverCoverState.isRetriever(installed.id())
                    || VentCoverProfile.find(installed.id()).isPresent() || PressureValveCoverProfile.find(installed.id()).isPresent() || DrainCoverProfile.find(installed.id()).isPresent()) && !hit.getBlockPos().equals(pos)) {
                return ItemInteractionResult.FAIL;
            }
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
        boolean crafting = org.gt6modern.core.attachment.CraftingCoverState.isCrafting(behavior.id());
        if (crafting && (!CraftingCoverInteractions.canUse(stack, level, pos, player, hit, blockEntity, host))) {
            return ItemInteractionResult.FAIL;
        }
        boolean conveyor = ConveyorCoverProfile.find(behavior.id()).isPresent();
        boolean pump = PumpCoverProfile.find(behavior.id()).isPresent();
        boolean vent = VentCoverProfile.find(behavior.id()).isPresent();
        boolean valve = PressureValveCoverProfile.find(behavior.id()).isPresent();
        boolean drain = DrainCoverProfile.find(behavior.id()).isPresent();
        boolean robotArm = RobotArmCoverProfile.find(behavior.id()).isPresent();
        boolean retriever = RetrieverCoverState.isRetriever(behavior.id());
        if ((conveyor || pump || vent || valve || drain || robotArm || retriever) && (!hit.getBlockPos().equals(pos)
                || !canUseConveyor(level, pos, player, direction, stack, blockEntity))) {
            return ItemInteractionResult.FAIL;
        }
        if (drain && !DrainCoverHosts.supports(blockEntity)) {
            message(player, "message.gt6modern.cover.drain.unsupported_host");
            return ItemInteractionResult.FAIL;
        }
        if (valve && !validPressureValveHit(level, pos, hit)) return ItemInteractionResult.FAIL;
        if (valve && !level.isClientSide && (!(level instanceof net.minecraft.server.level.ServerLevel server)
                || !PressureValveCoverHosts.canInstall(server, blockEntity, direction))) {
            message(player, "message.gt6modern.cover.pressure_valve.unsupported_host");
            return ItemInteractionResult.FAIL;
        }
        if (blockEntity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity relayHost
                && org.gt6modern.neoforge.machine.UniversalControlPorts.universal(relayHost)
                && behavior instanceof CatalogAttachmentBehavior detector
                && org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(detector)
                && (!hit.getBlockPos().equals(pos) || player.isSpectator()
                    || !player.mayUseItemAt(pos, direction, stack)
                    || (!level.isClientSide && !relayHost.canUseStorage(player)))) {
            return ItemInteractionResult.FAIL;
        }
        if (!compatibleHost(behavior.id(), blockEntity) || !host.canInstallAttachment(side)) {
            if (!level.isClientSide) {
                message(player, conveyor ? "message.gt6modern.cover.conveyor.unsupported_host"
                    : pump ? "message.gt6modern.cover.pump.unsupported_host"
                    : vent ? "message.gt6modern.cover.vent.unsupported_host"
                    : robotArm ? "message.gt6modern.cover.robot_arm.unsupported_host" : "message.gt6modern.cover.incompatible_host");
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
            if (conveyor && behavior instanceof CatalogAttachmentBehavior catalog) {
                initial = catalog.withOutward(initial, !ConveyorCoverHosts.isItemPipe(blockEntity));
            }
            if (pump && behavior instanceof CatalogAttachmentBehavior catalog) {
                initial = catalog.withOutward(initial, !PumpCoverHosts.isFluidPipe(blockEntity));
            }
            if (robotArm && behavior instanceof CatalogAttachmentBehavior catalog) {
                var configuration = RobotArmCoverProfile.find(behavior.id()).orElseThrow()
                    .initialConfiguration(RobotArmCoverHosts.isItemPipe(blockEntity));
                initial = catalog.withOutward(initial, configuration.outward()).withState(
                    initial.state().with("slot", Short.toString(configuration.selection())));
            }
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

        if (RetrieverCoverState.isRetriever(installed.id())) {
            return interactWithRetriever(stack, level, pos, player, side, component, installed, host);
        }
        if (RobotArmCoverProfile.find(installed.id()).isPresent()) {
            return interactWithRobotArm(stack, level, pos, player, side, component, installed, host);
        }
        if (ConveyorCoverProfile.find(installed.id()).isPresent()) {
            return interactWithConveyor(stack, level, pos, player, side, component, installed, host);
        }
        if (VentCoverProfile.find(installed.id()).isPresent() || PressureValveCoverProfile.find(installed.id()).isPresent() || DrainCoverProfile.find(installed.id()).isPresent()) {
            return interactWithVent(stack, level, pos, player, side, component, installed, host);
        }
        if (PumpCoverProfile.find(installed.id()).isPresent()) {
            return interactWithPump(stack, level, pos, player, side, component, installed, host);
        }

        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost
                && (lockerHost.isMaterialLocker() || (org.gt6modern.neoforge.machine.UniversalControlPorts.universal(lockerHost)
                    && universalDetector(installed)))) {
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
            if (runningDetector(installed) || (org.gt6modern.neoforge.machine.UniversalControlPorts.universal(lockerHost)
                    && universalDetector(installed))) {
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

    private static boolean universalDetector(SideAttachment attachment) {
        return Gt6Attachments.REGISTRY.require(attachment.id()) instanceof CatalogAttachmentBehavior catalog
            && org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(catalog);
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
        if (paid.isEmpty()) return ItemInteractionResult.FAIL;
        boolean configured = runningDetector(installed)
            ? component.configureLockerRunningDetector(side, action)
            : component.interact(side, AttachmentInteraction.tool(
                org.gt6modern.core.registry.NamespacedId.parse("gt6modern:" + action), 8, 8, false)).handled();
        if (!configured) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(stack, paid.get());
        player.getInventory().setChanged();
        SideAttachment current = component.attachment(side).orElseThrow();
        var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(current.id());
        if (!action.equals("screwdriver")) message(player, behavior.strong(current)
            ? "message.gt6modern.cover.redstone_emitter.output_strong" : "message.gt6modern.cover.redstone_emitter.output_weak");
        if (!action.equals("cutter")) {
            String normal = behavior.isProgressScale() ? "message.gt6modern.cover.progress_scale.scales_up"
                : "message.gt6modern.cover.running_detector.when_true";
            String inverted = behavior.isProgressScale() ? "message.gt6modern.cover.progress_scale.scales_down"
                : "message.gt6modern.cover.running_detector.when_false";
            message(player, behavior.inverted(current) ? inverted : normal);
        }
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

    private static boolean canUseConveyor(Level level, BlockPos pos, Player player,
            Direction face, ItemStack stack, BlockEntity owner) {
        if (player.level() != level || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, face, stack)
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return false;
        return level.isClientSide || level instanceof net.minecraft.server.level.ServerLevel server
            && ConveyorCoverHosts.current(server, owner);
    }

    private static ItemInteractionResult interactWithConveyor(ItemStack stack, Level level,
            BlockPos pos, Player player, AttachmentSide side, SideAttachmentComponent component,
            SideAttachment installed, SideAttachmentHost host) {
        String action = ToolItemStateAdapter.supportsAction(stack, "crowbar") ? "crowbar"
            : ToolItemStateAdapter.supportsAction(stack, "screwdriver") ? "screwdriver" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(host instanceof BlockEntity owner)
                || !canUseConveyor(level, pos, player, AttachmentDirections.direction(side), stack, owner)) {
            return ItemInteractionResult.FAIL;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        if (action.equals("screwdriver") && !ConveyorCoverHosts.supports(owner)) {
            message(player, "message.gt6modern.cover.conveyor.unsupported_host");
            return ItemInteractionResult.SUCCESS;
        }
        long work = action.equals("crowbar") ? ConveyorCoverProfile.CROWBAR_WORK
            : ConveyorCoverProfile.SCREWDRIVER_WORK;
        var paid = ToolItemStateAdapter.prepareUse(stack, action, work, level.random);
        if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
        if (action.equals("crowbar")) {
            if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            ItemStack returned = returnedCover(installed);
            if (!player.addItem(returned)) player.drop(returned, false);
            message(player, removedMessage(installed.id()));
        } else {
            if (!component.configureConveyor(side, ConveyorCoverHosts.isItemPipe(owner))) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            var now = component.attachment(side).orElseThrow();
            boolean outward = ((CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(now.id())).outward(now);
            message(player, outward ? "message.gt6modern.cover.conveyor.outward"
                : "message.gt6modern.cover.conveyor.inward");
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    private static boolean unreadableRetriever(Object owner) {
        return owner instanceof BrassItemPipeBlockEntity brass && brass.hasUnreadableRetrieverSnapshot()
            || owner instanceof CatalogTransportBlockEntity catalog && catalog.hasUnreadableRetrieverSnapshot();
    }

    private static ItemInteractionResult interactWithRetriever(ItemStack stack, Level level,
            BlockPos pos, Player player, AttachmentSide side, SideAttachmentComponent component,
            SideAttachment installed, SideAttachmentHost host) {
        if (!(host instanceof BlockEntity owner) || unreadableRetriever(owner)
                || !canUseConveyor(level, pos, player, AttachmentDirections.direction(side), stack, owner))
            return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        String action = ToolItemStateAdapter.supportsAction(stack, "crowbar") ? "crowbar"
            : ToolItemStateAdapter.supportsAction(stack, "screwdriver") ? "screwdriver"
            : ToolItemStateAdapter.supportsAction(stack, "softhammer") ? "softhammer"
            : ToolItemStateAdapter.supportsAction(stack, "magnifyingglass") ? "magnifyingglass" : null;
        if (!ConveyorCoverHosts.isItemPipe(owner) && !"crowbar".equals(action)) return ItemInteractionResult.FAIL;
        if (action == null) {
            if (stack.isEmpty() || RetrieverCoverState.rawSample(installed) != null) return ItemInteractionResult.SUCCESS;
            var captured = RetrieverCoverSamples.capture(installed, stack, level.registryAccess());
            if (captured.isEmpty() || !component.updateRetriever(side, installed, captured.orElseThrow())) return ItemInteractionResult.FAIL;
            message(player, "message.gt6modern.cover.retriever.sample", stack.getHoverName());
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                net.minecraft.sounds.SoundSource.BLOCKS, 0.3F, 1.0F);
            return ItemInteractionResult.SUCCESS;
        }
        long work = switch (action) {
            case "crowbar" -> RetrieverCoverProfile.CROWBAR_WORK;
            case "screwdriver" -> RetrieverCoverProfile.SCREWDRIVER_WORK;
            case "softhammer" -> RetrieverCoverProfile.SOFT_HAMMER_WORK;
            default -> RetrieverCoverProfile.MAGNIFYING_GLASS_WORK;
        };
        var paid = ToolItemStateAdapter.prepareUse(stack, action, work, level.random);
        if (paid.isEmpty() || paid.orElseThrow().damage() > paid.orElseThrow().maximumDurability()) return ItemInteractionResult.FAIL;
        if (action.equals("crowbar")) {
            if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.orElseThrow());
            ItemStack returned = returnedCover(installed);
            if (!player.addItem(returned)) player.drop(returned, false);
            message(player, removedMessage(installed.id()));
        } else {
            SideAttachment next = action.equals("screwdriver") ? RetrieverCoverState.toggle(installed)
                : action.equals("softhammer") ? RetrieverCoverState.clear(installed) : installed;
            if (!component.updateRetriever(side, installed, next)) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.orElseThrow());
            if (action.equals("screwdriver")) message(player, RetrieverCoverState.inverted(next)
                ? "message.gt6modern.cover.retriever.inverted" : "message.gt6modern.cover.retriever.normal");
            else if (RetrieverCoverState.rawSample(next) == null) message(player, "message.gt6modern.cover.retriever.empty");
            else {
                var sample = RetrieverCoverSamples.read(next, level.registryAccess());
                if (sample.isEmpty()) message(player, "message.gt6modern.cover.retriever.invalid");
                else message(player, "message.gt6modern.cover.retriever.sample", sample.orElseThrow().getHoverName());
            }
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult interactWithRobotArm(ItemStack stack, Level level,
            BlockPos pos, Player player, AttachmentSide side, SideAttachmentComponent component,
            SideAttachment installed, SideAttachmentHost host) {
        String action = ToolItemStateAdapter.supportsAction(stack, "crowbar") ? "crowbar"
            : ToolItemStateAdapter.supportsAction(stack, "monkeywrench") ? "monkeywrench"
            : ToolItemStateAdapter.supportsAction(stack, "screwdriver") ? "screwdriver"
            : ToolItemStateAdapter.supportsAction(stack, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(host instanceof BlockEntity owner)
                || !canUseConveyor(level, pos, player, AttachmentDirections.direction(side), stack, owner)) {
            return ItemInteractionResult.FAIL;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        if (!action.equals("crowbar") && !RobotArmCoverHosts.supports(owner)) {
            message(player, "message.gt6modern.cover.robot_arm.unsupported_host");
            return ItemInteractionResult.SUCCESS;
        }
        long work = switch (action) {
            case "crowbar" -> RobotArmCoverProfile.CROWBAR_WORK;
            case "monkeywrench" -> RobotArmCoverProfile.MONKEYWRENCH_WORK;
            case "screwdriver" -> RobotArmCoverProfile.SCREWDRIVER_WORK;
            default -> RobotArmCoverProfile.MAGNIFYING_GLASS_WORK;
        };
        var paid = ToolItemStateAdapter.prepareUse(stack, action, work, level.random);
        if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
        if (action.equals("crowbar")) {
            if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            ItemStack returned = returnedCover(installed);
            if (!player.addItem(returned)) player.drop(returned, false);
            message(player, removedMessage(installed.id()));
        } else {
            if (!action.equals("magnifyingglass") && !component.configureRobotArm(side,
                    RobotArmCoverHosts.isItemPipe(owner), action, player.isShiftKeyDown())) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            var now = component.attachment(side).orElseThrow();
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(now.id());
            var config = new RobotArmCoverProfile.Configuration((short) behavior.slot(now), behavior.outward(now));
            if (action.equals("monkeywrench")) message(player, config.outward()
                ? "message.gt6modern.cover.robot_arm.outward" : "message.gt6modern.cover.robot_arm.inward");
            else message(player, config.selectsSource() ? "message.gt6modern.cover.robot_arm.source_slot"
                : "message.gt6modern.cover.robot_arm.target_slot", config.rawSlot());
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    private static boolean validPressureValveHit(Level level, BlockPos pos, BlockHitResult hit) {
        if (!hit.getBlockPos().equals(pos)) return false;
        double x = hit.getLocation().x - pos.getX(), y = hit.getLocation().y - pos.getY(), z = hit.getLocation().z - pos.getZ();
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || x < -1e-6 || x > 1.000001 || y < -1e-6 || y > 1.000001 || z < -1e-6 || z > 1.000001) return false;
        // Uncovered pipes have inset outlines; installed covers select the full cube.
        // Verify the actual current outline, never assume every legitimate face is at 0/1.
        var normal = net.minecraft.world.phys.Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.001);
        var shape = level.getBlockState(pos).getShape(level, pos);
        var actual = shape.clip(hit.getLocation().add(normal), hit.getLocation().subtract(normal), pos);
        return actual != null && actual.getDirection() == hit.getDirection()
            && actual.getLocation().distanceToSqr(hit.getLocation()) <= 1e-10;
    }

    /** Only actual Valve or its retained historical disconnect face owns this host-wrench route. */
    private static ItemInteractionResult pressureValveWrench(ItemStack stack, Level level, BlockPos pos,
            Player player, BlockHitResult hit, BlockEntity owner) {
        if (!ToolItemStateAdapter.supportsAction(stack, "wrench") || !PressureValveCoverHosts.supports(owner))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Direction face = org.gt6modern.neoforge.machine.SensorPanelInteractions.wrenchTarget(hit.getDirection(),
            hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
        if (face == null || !(PressureValveCoverHosts.hasValve(owner, face) || PressureValveCoverHosts.disconnected(owner, face)))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!validPressureValveHit(level, pos, hit) || !canUseConveyor(level, pos, player, face, stack, owner)
                || PressureValveCoverHosts.unreadable(owner)) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)
                || PumpCoverHosts.loadedChunk(server, pos.relative(face)) == null) return ItemInteractionResult.FAIL;
        boolean before = PressureValveCoverHosts.disconnected(owner, face);
        if (before && PressureValveCoverHosts.hasValve(owner, face) && PressureValveCoverHosts.adjacentPipe(server, owner, face))
            return ItemInteractionResult.FAIL;
        var original = ToolItemStateAdapter.read(stack);
        var paid = ToolItemStateAdapter.prepareUse(stack, "wrench", 10_000, level.random);
        if (original.isEmpty() || paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()
                || PressureValveCoverHosts.disconnected(owner, face) != before) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(stack, paid.get());
        if (!PressureValveCoverHosts.setDisconnected(owner, face, !before)) {
            ToolItemStateAdapter.write(stack, original.get());
            return ItemInteractionResult.FAIL;
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    /** AbstractCoverAttachment forwards every non-crowbar action to the actual host. */
    private static ItemInteractionResult interactWithVent(ItemStack stack, Level level,
            BlockPos pos, Player player, AttachmentSide side, SideAttachmentComponent component,
            SideAttachment installed, SideAttachmentHost host) {
        if (!ToolItemStateAdapter.supportsAction(stack, "crowbar")) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(host instanceof BlockEntity owner)
                || !canUseConveyor(level, pos, player, AttachmentDirections.direction(side), stack, owner)) {
            return ItemInteractionResult.FAIL;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        var paid = ToolItemStateAdapter.prepareUse(stack, "crowbar", VentCoverProfile.CROWBAR_WORK, level.random);
        if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
        if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(stack, paid.get());
        ItemStack returned = returnedCover(installed);
        if (!player.addItem(returned)) player.drop(returned, false);
        player.getInventory().setChanged();
        message(player, removedMessage(installed.id()));
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult interactWithPump(ItemStack stack, Level level,
            BlockPos pos, Player player, AttachmentSide side, SideAttachmentComponent component,
            SideAttachment installed, SideAttachmentHost host) {
        String action = ToolItemStateAdapter.supportsAction(stack, "crowbar") ? "crowbar"
            : ToolItemStateAdapter.supportsAction(stack, "screwdriver") ? "screwdriver" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(host instanceof BlockEntity owner)
                || !canUseConveyor(level, pos, player, AttachmentDirections.direction(side), stack, owner)) {
            return ItemInteractionResult.FAIL;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        if (action.equals("screwdriver") && !PumpCoverHosts.supports(owner)) {
            message(player, "message.gt6modern.cover.pump.unsupported_host");
            return ItemInteractionResult.SUCCESS;
        }
        long work = action.equals("crowbar") ? PumpCoverProfile.CROWBAR_WORK
            : PumpCoverProfile.SCREWDRIVER_WORK;
        var paid = ToolItemStateAdapter.prepareUse(stack, action, work, level.random);
        if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
        if (action.equals("crowbar")) {
            if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            ItemStack returned = returnedCover(installed);
            if (!player.addItem(returned)) player.drop(returned, false);
            message(player, removedMessage(installed.id()));
        } else {
            if (!component.configurePump(side, PumpCoverHosts.isFluidPipe(owner))) return ItemInteractionResult.FAIL;
            ToolItemStateAdapter.write(stack, paid.get());
            var now = component.attachment(side).orElseThrow();
            boolean outward = ((CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(now.id())).outward(now);
            message(player, outward ? "message.gt6modern.cover.pump.outward"
                : "message.gt6modern.cover.pump.inward");
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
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
        if (host instanceof CatalogTransportBlockEntity pipe && pipe.foam() != null && !pipe.foam().allows(player))
            return InteractionResult.FAIL;
        if (unreadableRetriever(host) || PressureValveCoverHosts.unreadable(host)) return InteractionResult.FAIL;
        Direction direction = hit.getDirection();
        AttachmentSide side = AttachmentDirections.attachmentSide(direction);
        SideAttachmentComponent component = host.attachments();
        SideAttachment installed = component.attachment(side).orElse(null);
        if (installed == null) {
            return InteractionResult.PASS;
        }
        if (org.gt6modern.core.attachment.CraftingCoverState.isCrafting(installed.id())) {
            var result = CraftingCoverInteractions.use(player.getMainHandItem(), level, pos, player, hit,
                (BlockEntity) host, host, installed);
            return result == ItemInteractionResult.SUCCESS ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (VentCoverProfile.find(installed.id()).isPresent() || PressureValveCoverProfile.find(installed.id()).isPresent() || DrainCoverProfile.find(installed.id()).isPresent()) return InteractionResult.PASS;
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (ConveyorCoverProfile.find(installed.id()).isPresent() || PumpCoverProfile.find(installed.id()).isPresent()
                || RetrieverCoverState.isRetriever(installed.id())) return InteractionResult.SUCCESS;
        boolean selector = component.isSelector(side);
        if (selector && (player.isSpectator()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, AttachmentDirections.direction(side), ItemStack.EMPTY))) {
            return InteractionResult.PASS;
        }
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost
                && ((lockerHost.isMaterialLocker() && runningDetector(installed))
                    || (org.gt6modern.neoforge.machine.UniversalControlPorts.universal(lockerHost)
                        && universalDetector(installed)))) return InteractionResult.SUCCESS;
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
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity relayHost
                && org.gt6modern.neoforge.machine.UniversalControlPorts.universal(relayHost)
                && behavior instanceof CatalogAttachmentBehavior detector
                && org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(detector)) {
            return org.gt6modern.neoforge.machine.UniversalDetectorCovers.signal(
                relayHost, coverSide, detector, attachment, false);
        }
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
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity relayHost
                && org.gt6modern.neoforge.machine.UniversalControlPorts.universal(relayHost)
                && behavior instanceof CatalogAttachmentBehavior detector
                && org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(detector)) {
            return org.gt6modern.neoforge.machine.UniversalDetectorCovers.signal(
                relayHost, coverSide, detector, attachment, true);
        }
        if (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity lockerHost && lockerHost.isMaterialLocker()
                && runningDetector(attachment) && behavior instanceof CatalogAttachmentBehavior detector) {
            return detector.progressScaleStrongSignal(attachment);
        }
        return behavior instanceof CatalogAttachmentBehavior catalog
                && catalog.isProgressScale()
            ? catalog.progressScaleStrongSignal(attachment)
            : 0;
    }

    /** Source cover wrapper for universal relays: an output override may legitimately be zero. */
    public static int relayWeakSignal(net.minecraft.world.level.BlockGetter level, BlockPos pos,
            Direction queryDirection, int nativeSignal) {
        return overridesRelaySignal(level, pos, queryDirection)
            ? weakSignal(level, pos, queryDirection) : nativeSignal;
    }

    public static int relayStrongSignal(net.minecraft.world.level.BlockGetter level, BlockPos pos,
            Direction queryDirection, int nativeSignal) {
        return overridesRelaySignal(level, pos, queryDirection)
            ? strongSignal(level, pos, queryDirection) : nativeSignal;
    }

    private static boolean overridesRelaySignal(net.minecraft.world.level.BlockGetter level, BlockPos pos,
            Direction queryDirection) {
        SideAttachmentHost host = host(level, pos);
        if (host == null) return false;
        SideAttachment attachment = host.attachments().attachment(
            AttachmentDirections.attachmentSide(queryDirection.getOpposite())).orElse(null);
        if (attachment == null) return false;
        if (RedstoneEmitterCoverBehavior.ID.equals(attachment.id())) return true;
        AttachmentBehavior behavior = Gt6Attachments.REGISTRY.require(attachment.id());
        return behavior instanceof CatalogAttachmentBehavior catalog
            && (catalog.isProgressScale()
                || (host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity relay
                    && org.gt6modern.neoforge.machine.UniversalControlPorts.universal(relay)
                    && org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(catalog)));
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
        if (RetrieverCoverState.isRetriever(id) && !ConveyorCoverHosts.isItemPipe(blockEntity)) return false;
        if (ConveyorCoverProfile.find(id).isPresent() && !ConveyorCoverHosts.supports(blockEntity)) return false;
        if (PumpCoverProfile.find(id).isPresent() && !PumpCoverHosts.supports(blockEntity)) return false;
        if (DrainCoverProfile.find(id).isPresent() && !DrainCoverHosts.supports(blockEntity)) return false;
        if (VentCoverProfile.find(id).isPresent() && !VentCoverHosts.supports(blockEntity)) return false;
        if (PressureValveCoverProfile.find(id).isPresent() && !PressureValveCoverHosts.supports(blockEntity)) return false;
        if (RobotArmCoverProfile.find(id).isPresent() && !RobotArmCoverHosts.supports(blockEntity)) return false;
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
