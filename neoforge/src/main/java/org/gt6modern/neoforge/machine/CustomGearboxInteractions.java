// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Paid, server-owned assembly edits. The source hand tachometer is a zero-cost diagnostic item. */
final class CustomGearboxInteractions {
    private CustomGearboxInteractions() { }

    static String action(ItemStack held) {
        if (!held.isEmpty() && BuiltInRegistries.ITEM.getKey(held.getItem()).toString()
                .equals("gt6modern:standalone_multi_item_random_tools_10004")) return "tachometer";
        for (String action : new String[]{"wrench", "monkeywrench", "softhammer", "magnifyingglass"}) {
            if (ToolItemStateAdapter.supportsAction(held, action)) return action;
        }
        return null;
    }

    static ItemInteractionResult use(CustomGearboxBlockEntity host, ItemStack held, Player player,
                                     InteractionHand hand, BlockHitResult hit) {
        String action = action(held);
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var level = host.getLevel();
        if (level == null || host.hasUnreadableState()) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!host.live() || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, host.getBlockPos())
                || !player.mayUseItemAt(host.getBlockPos(), hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        var raw = hit.getLocation().subtract(host.getBlockPos().getX(), host.getBlockPos().getY(), host.getBlockPos().getZ());
        Direction face = SensorPanelInteractions.wrenchTarget(hit.getDirection(), raw.x, raw.y, raw.z);
        int configuration = host.configuration();
        boolean jammed = host.state().jammed();
        boolean remove = action.equals("wrench") && (configuration & (1 << face.ordinal())) != 0;
        int supplier = -1;
        if (action.equals("wrench") && !remove && !player.isCreative()) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                if (compatibleGear(host, player.getInventory().getItem(slot))) { supplier = slot; break; }
            }
            if (supplier < 0) {
                player.displayClientMessage(Component.translatable("message.gt6modern.custom_gearbox.missing_gear"), false);
                return ItemInteractionResult.FAIL;
            }
        }
        ItemStack beforeTool = held.copy();
        ItemStack beforeGear = supplier < 0 ? ItemStack.EMPTY : player.getInventory().getItem(supplier).copy();
        boolean freeUse = action.equals("tachometer") || player.isCreative();
        var prepared = freeUse ? java.util.Optional.<org.gt6modern.core.machine.tool.ToolItemState>empty()
            : ToolItemStateAdapter.prepareUse(held, action, action.equals("magnifyingglass") ? 1 : 10000, level.random);
        if ((!freeUse && prepared.isEmpty()) || !host.live()
                || host.configuration() != configuration || host.state().jammed() != jammed
                || player.getItemInHand(hand) != held || !ItemStack.matches(held, beforeTool)
                || supplier >= 0 && !ItemStack.matches(beforeGear, player.getInventory().getItem(supplier))) {
            return ItemInteractionResult.FAIL;
        }
        // Settle both inputs before configure() notifies neighbours; callbacks cannot spend an unpaid edit.
        if (supplier >= 0) player.getInventory().getItem(supplier).shrink(1);
        prepared.ifPresent(state -> ToolItemStateAdapter.write(held, state));
        switch (action) {
            case "wrench" -> {
                host.configure(configuration ^ (1 << face.ordinal()));
                if (remove) {
                    var gear = host.materialStack("gear_gt", 1);
                    if (!player.getInventory().add(gear)) net.minecraft.world.level.block.Block.popResource(level, host.getBlockPos().relative(face), gear);
                }
            }
            case "monkeywrench" -> host.configure(toggleAxis(configuration, face));
            case "softhammer" -> host.toggleJam();
            case "tachometer" -> {
                for (Direction side : Direction.values()) {
                    if (host.state().connected(side.ordinal())) player.displayClientMessage(Component.translatable(
                        "message.gt6modern.custom_gearbox." + ((host.state().lastInputSides() & (1 << side.ordinal())) != 0 ? "accepts" : "emits"),
                        Component.translatable("direction.gt6modern." + side.getName())), false);
                }
                player.displayClientMessage(Component.translatable("message.gt6modern.custom_gearbox.rotation", host.state().transferredLast()), false);
            }
            case "magnifyingglass" -> {
                host.recheckGears();
                player.displayClientMessage(Component.translatable("message.gt6modern.custom_gearbox."
                    + (!host.state().gearsWork() ? "invalid" : host.state().jammed() ? "jammed" : "valid")), false);
            }
            default -> throw new IllegalStateException("Unknown gearbox action");
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    static int toggleAxis(int configuration, Direction face) {
        int axis = switch (face.getAxis()) { case X -> 1; case Y -> 2; case Z -> 3; };
        return (configuration & 63) | ((configuration >>> 6) == axis ? 0 : axis << 6);
    }

    static boolean compatibleGear(CustomGearboxBlockEntity host, ItemStack stack) {
        if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("gt6modern:form_gear_gt")) return false;
        // Pinned mToThis is reverse ore re-registration, not forging targets or ANY.Steel membership.
        // These thirteen concrete materials have no distinct registered component aliases in that set.
        return host.definition().materialId().equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()));
    }
}
