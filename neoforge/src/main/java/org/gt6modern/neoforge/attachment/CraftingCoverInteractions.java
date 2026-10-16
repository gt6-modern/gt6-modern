// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.CraftingCoverState;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Exact1001: paid tools or a vanilla player-owned workbench, before generic cover fallbacks. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "gt6modern")
public final class CraftingCoverInteractions {
    private CraftingCoverInteractions() { }

    /** Restore the normal block route for source sneak-use without overriding another mod's decision. */
    @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !event.getUseBlock().isDefault() || !event.getEntity().isSecondaryUseActive()) return;
        var level = event.getLevel(); var pos = event.getPos();
        if (!level.hasChunkAt(pos)) return;
        var owner = level.getBlockEntity(pos);
        if (!(owner instanceof SideAttachmentHost host)) return;
        var side = AttachmentDirections.attachmentSide(event.getHitVec().getDirection());
        boolean crafting = level.isClientSide
            ? java.util.Optional.ofNullable(host.attachments().visibleVisuals(true).get(side))
                .map(v -> CraftingCoverState.isCrafting(v.id())).orElse(false)
            : host.attachments().attachment(side).map(v -> CraftingCoverState.isCrafting(v.id())).orElse(false);
        var held = event.getEntity().getItemInHand(event.getHand());
        if (!crafting || !canAccess(held, level, pos, event.getEntity(), event.getHitVec(), owner, host)
                || !host.canInstallAttachment(side) && !ToolItemStateAdapter.supportsAction(held, "crowbar")) return;
        event.setUseBlock(net.neoforged.neoforge.common.util.TriState.TRUE);
    }

    static boolean canUse(ItemStack stack, Level level, BlockPos pos, Player player,
            BlockHitResult hit, BlockEntity owner, SideAttachmentHost host) {
        return canAccess(stack, level, pos, player, hit, owner, host)
            && host.canInstallAttachment(AttachmentDirections.attachmentSide(hit.getDirection()));
    }

    /** Recovery of an existing paid cover does not require permission to install a new one. */
    private static boolean canAccess(ItemStack stack, Level level, BlockPos pos, Player player,
            BlockHitResult hit, BlockEntity owner, SideAttachmentHost host) {
        if (!hit.getBlockPos().equals(pos) || owner != host || !owner.getBlockPos().equals(pos)
                || player.level() != level || player.isSpectator() || !player.mayBuild()
                || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64
                || (player.getMainHandItem() != stack && player.getOffhandItem() != stack)) return false;
        return level.isClientSide || level instanceof ServerLevel server && ConveyorCoverHosts.current(server, owner);
    }

    static ItemInteractionResult use(ItemStack stack, Level level, BlockPos pos, Player player,
            BlockHitResult hit, BlockEntity owner, SideAttachmentHost host, SideAttachment installed) {
        if (!CraftingCoverState.isCrafting(installed.id()) || !canAccess(stack, level, pos, player, hit, owner, host))
            return ItemInteractionResult.FAIL;
        var side = AttachmentDirections.attachmentSide(hit.getDirection());
        var component = host.attachments();
        if (!component.attachment(side).filter(installed::equals).isPresent()) return ItemInteractionResult.FAIL;
        String action = ToolItemStateAdapter.supportsAction(stack, "crowbar") ? "crowbar"
            : ToolItemStateAdapter.supportsAction(stack, "chisel") ? "chisel" : null;
        if (!"crowbar".equals(action) && !host.canInstallAttachment(side)) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return ItemInteractionResult.FAIL;
        if (action != null) {
            long work = action.equals("crowbar") ? CraftingCoverState.CROWBAR_COST : CraftingCoverState.CHISEL_COST;
            var paid = ToolItemStateAdapter.prepareUse(stack, action, work, level.random);
            if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
            if (action.equals("crowbar")) {
                if (component.remove(side).isEmpty()) return ItemInteractionResult.FAIL;
                ToolItemStateAdapter.write(stack, paid.get());
                var returned = SideAttachmentInteractions.returnedCover(installed);
                if (!player.addItem(returned)) player.drop(returned, false);
            } else {
                var result = component.interact(side, AttachmentInteraction.tool(
                    new NamespacedId("gt6modern", "chisel"), 8, 8, player.isShiftKeyDown()));
                if (!result.handled()) return ItemInteractionResult.FAIL;
                ToolItemStateAdapter.write(stack, paid.get());
            }
            player.getInventory().setChanged();
            return ItemInteractionResult.SUCCESS;
        }
        // The source menu remains valid after moving away/removing the host. Each open gets a
        // separate vanilla grid; ordinary result slots, remainder rules and close cleanup apply.
        var opened = serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, actor) ->
            new CraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos)) {
                @Override public boolean stillValid(Player viewer) { return true; }
            }, Component.translatable("container.crafting")));
        return opened.isPresent() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.FAIL;
    }
}
