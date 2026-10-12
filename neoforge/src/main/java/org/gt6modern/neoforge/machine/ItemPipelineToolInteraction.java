// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;

/** Source tool costs and hit geometry, committed only by the authoritative current interaction. */
final class ItemPipelineToolInteraction {
    private ItemPipelineToolInteraction() { }
    static boolean mayUse(Level level, BlockPos pos, Player player, ItemStack held, BlockHitResult hit) {
        return player.level() == level && pos.equals(hit.getBlockPos()) && !player.isSpectator() && player.mayBuild()
            && level.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), held);
    }
    static Direction wrenchFacing(BlockHitResult hit, BlockPos pos) {
        return SensorPanelInteractions.wrenchTarget(hit.getDirection(), hit.getLocation().x - pos.getX(),
            hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
    }
    static ItemInteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack held, BlockHitResult hit) {
        String action = ToolItemStateAdapter.supportsAction(held, "wrench") ? "wrench"
            : ToolItemStateAdapter.supportsAction(held, "softhammer") ? "softhammer"
            : ToolItemStateAdapter.supportsAction(held, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null || !(level.getBlockEntity(pos) instanceof LongDistanceItemPipelineBlockEntity endpoint)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        if (!mayUse(level, pos, player, held, hit) || player.getItemInHand(hand) != held) return ItemInteractionResult.FAIL;
        ItemStack before = held.copy();
        var state = endpoint.getBlockState();
        boolean stopped = endpoint.stopped();
        var prepared = ToolItemStateAdapter.prepareUse(held, action, action.equals("magnifyingglass") ? 1 : 10000, level.random);
        if (prepared.isEmpty() || player.getItemInHand(hand) != held || !ItemStack.matches(before, held)
                || endpoint.isRemoved() || level.getBlockEntity(pos) != endpoint || endpoint.getBlockState() != state
                || endpoint.stopped() != stopped || !mayUse(level, pos, player, held, hit)) return ItemInteractionResult.FAIL;
        if (action.equals("wrench")) {
            Direction facing = wrenchFacing(hit, pos);
            if (facing == null || state.getValue(BlockStateProperties.FACING) != facing
                    && !level.setBlock(pos, state.setValue(BlockStateProperties.FACING, facing), Block.UPDATE_ALL)) return ItemInteractionResult.FAIL;
        } else if (action.equals("softhammer")) {
            LongDistanceItemPipelines.rescan(endpoint);
        } else if (!inspectController(endpoint, hit.getDirection(), player)) {
            var info = LongDistanceItemPipelines.inspect(endpoint);
            if (info.sender().isPresent()) {
                player.displayClientMessage(Component.translatable("message.gt6modern.pipeline.is_target"), false);
                coordinates(player, "message.gt6modern.pipeline.sender", info.sender().orElseThrow());
            } else {
                player.displayClientMessage(Component.translatable(info.hasLoadedTarget()
                    ? "message.gt6modern.pipeline.has_target" : "message.gt6modern.pipeline.no_target"), false);
                info.targetHint().ifPresent(target -> coordinates(player, "message.gt6modern.pipeline.target_hint", target));
            }
        }
        ToolItemStateAdapter.write(held, prepared.orElseThrow());
        player.getInventory().setChanged();
        return ItemInteractionResult.sidedSuccess(false);
    }
    private static boolean inspectController(LongDistanceItemPipelineBlockEntity endpoint, Direction side, Player player) {
        var cover = endpoint.attachments().attachment(AttachmentDirections.attachmentSide(side)).orElse(null);
        if (cover == null || !Gt6Attachments.CATALOG.get(cover.id())
                .filter(entry -> "CoverControllerRedstone".equals(entry.legacyClass())).isPresent()) return false;
        var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(cover.id());
        player.displayClientMessage(Component.translatable(behavior.inverted(cover)
            ? "message.gt6modern.cover.machine_controller.off" : "message.gt6modern.cover.machine_controller.on"), false);
        return true;
    }
    private static void coordinates(Player player, String key, BlockPos pos) {
        player.displayClientMessage(Component.translatable(key, pos.getX(), pos.getY(), pos.getZ()), false);
    }
}
