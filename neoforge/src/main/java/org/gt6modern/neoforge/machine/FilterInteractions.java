// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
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
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Source all-face GUI opening and real, permission-checked Filter tool actions. */
public final class FilterInteractions {
    private FilterInteractions() { }

    public static InteractionResult useWithoutItem(Level level, BlockPos pos, Player player,
        BlockHitResult hit, FilterRuntime runtime) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!permitted(level, pos, player, hit, ItemStack.EMPTY, runtime)) return InteractionResult.FAIL;
        open(player, runtime);
        return InteractionResult.SUCCESS;
    }

    public static ItemInteractionResult useItemOn(ItemStack stack, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit, FilterRuntime runtime) {
        // Consume the offhand callback without a second GUI or tool action.
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.SUCCESS;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!permitted(level, pos, player, hit, stack, runtime)
            || stack != player.getItemInHand(hand)) return ItemInteractionResult.FAIL;

        String action = action(stack);
        if (action.isEmpty()) {
            open(player, runtime);
            return ItemInteractionResult.SUCCESS;
        }
        Direction target = null;
        if (action.equals("wrench") || action.equals("monkeywrench")) {
            var coordinates = SensorPanelInteractions.rawCoordinates(hit);
            target = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
                coordinates.x, coordinates.y, coordinates.z);
            if (target == null) return ItemInteractionResult.FAIL;
        }
        var prepared = ToolItemStateAdapter.prepareUse(stack, action, sourceWork(action), level.random);
        if (prepared.isEmpty()) return ItemInteractionResult.FAIL;
        switch (action) {
            case "screwdriver" -> runtime.toggleInverted();
            case "softhammer" -> runtime.clear();
            case "wrench" -> runtime.setFront(target);
            case "monkeywrench" -> runtime.setSecond(target);
            case "magnifyingglass" -> { }
            default -> throw new IllegalStateException(action);
        }
        // Source charges a valid action even when reset or facing is unchanged.
        ToolItemStateAdapter.write(stack, prepared.get());
        player.getInventory().setChanged();
        if (action.equals("softhammer")) {
            player.displayClientMessage(Component.translatable("message.gt6modern.filter.cleared"), false);
        } else {
            player.displayClientMessage(mode(runtime.state().inverted()), false);
        }
        player.displayClientMessage(facings(runtime.front(), runtime.second()), false);
        return ItemInteractionResult.SUCCESS;
    }

    private static boolean permitted(Level level, BlockPos pos, Player player, BlockHitResult hit,
        ItemStack stack, FilterRuntime runtime) {
        return runtime != null && runtime.host().getLevel() == level
            && runtime.host().getBlockPos().equals(pos) && hit.getBlockPos().equals(pos)
            && runtime.canUse(player) && player.mayUseItemAt(pos, hit.getDirection(), stack);
    }

    private static void open(Player player, FilterRuntime runtime) {
        player.openMenu(new SimpleMenuProvider(
            (id, inventory, actor) -> actor == player && runtime.canUse(actor)
                ? new FilterMenu(id, inventory, runtime) : null,
            Component.translatable(runtime.profile().prefix()
                ? "gui.gt6modern.filter.prefix_title" : "gui.gt6modern.filter.title")));
    }

    static String action(ItemStack stack) {
        for (String action : List.of("screwdriver", "softhammer", "magnifyingglass", "wrench", "monkeywrench")) {
            if (ToolItemStateAdapter.supportsAction(stack, action)) return action;
        }
        return "";
    }

    static long sourceWork(String action) {
        return switch (action) {
            case "screwdriver" -> 2000L;
            case "softhammer", "wrench", "monkeywrench" -> 10000L;
            case "magnifyingglass" -> 1L;
            default -> throw new IllegalArgumentException("Unsupported Filter tool action: " + action);
        };
    }

    public static Component mode(boolean inverted) {
        return Component.translatable(inverted
            ? "gui.gt6modern.filter.blacklist" : "gui.gt6modern.filter.whitelist");
    }

    public static Component direction(Direction direction) {
        return Component.translatable("gui.gt6modern.filter.direction." + direction.getName());
    }

    public static Component facings(Direction front, Direction second) {
        return Component.translatable("gui.gt6modern.filter.facings", direction(front), direction(second));
    }

    public static void appendTooltips(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.open"));
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.screwdriver"));
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.soft_hammer"));
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.wrench"));
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.monkey_wrench"));
        tooltip.add(Component.translatable("tooltip.gt6modern.filter.magnifying_glass"));
    }
}
