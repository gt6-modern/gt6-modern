// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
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

/** Endpoint reset and diagnostic source actions, paid through the unique shared tool state. */
final class FluidPipelineToolInteraction {
    private FluidPipelineToolInteraction() { }
    static ItemInteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack held,
                                     BlockHitResult hit) {
        String action = ToolItemStateAdapter.supportsAction(held, "wrench") ? "wrench"
            : ToolItemStateAdapter.supportsAction(held, "softhammer") ? "softhammer"
            : ToolItemStateAdapter.supportsAction(held, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null || !(level.getBlockEntity(pos) instanceof LongDistanceFluidPipelineBlockEntity endpoint)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        var before = held.copy();
        var state = endpoint.getBlockState();
        boolean stopped = endpoint.stopped();
        var prepared = ToolItemStateAdapter.prepareUse(held, action,
            action.equals("magnifyingglass") ? 1 : 10000, level.random);
        if (prepared.isEmpty() || player.getItemInHand(hand) != held || held.getCount() != before.getCount()
                || !ItemStack.isSameItemSameComponents(before, held) || endpoint.isRemoved()
                || level.getBlockEntity(pos) != endpoint || endpoint.getBlockState() != state || endpoint.stopped() != stopped) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (action.equals("wrench")) {
            var facing = wrenchFacing(hit, pos);
            if (state.getValue(BlockStateProperties.FACING) != facing
                && !level.setBlock(pos, state.setValue(BlockStateProperties.FACING, facing), Block.UPDATE_ALL)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        } else if (action.equals("softhammer")) {
            LongDistanceFluidPipelines.rescan(endpoint);
        } else {
            var info = LongDistanceFluidPipelines.inspect(endpoint);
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
        return ItemInteractionResult.sidedSuccess(false);
    }

    /** Pinned UT.Code.getSideWrenching: centers keep the face, edges select the edge, corners select opposite. */
    private static net.minecraft.core.Direction wrenchFacing(BlockHitResult hit, BlockPos pos) {
        double x = hit.getLocation().x - pos.getX();
        double y = hit.getLocation().y - pos.getY();
        double z = hit.getLocation().z - pos.getZ();
        var side = hit.getDirection();
        return switch (side) {
            case DOWN, UP -> x < 0.25 ? z < 0.25 || z > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.WEST
                : x > 0.75 ? z < 0.25 || z > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.EAST
                : z < 0.25 ? net.minecraft.core.Direction.NORTH : z > 0.75 ? net.minecraft.core.Direction.SOUTH : side;
            case NORTH, SOUTH -> x < 0.25 ? y < 0.25 || y > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.WEST
                : x > 0.75 ? y < 0.25 || y > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.EAST
                : y < 0.25 ? net.minecraft.core.Direction.DOWN : y > 0.75 ? net.minecraft.core.Direction.UP : side;
            case WEST, EAST -> z < 0.25 ? y < 0.25 || y > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.NORTH
                : z > 0.75 ? y < 0.25 || y > 0.75 ? side.getOpposite() : net.minecraft.core.Direction.SOUTH
                : y < 0.25 ? net.minecraft.core.Direction.DOWN : y > 0.75 ? net.minecraft.core.Direction.UP : side;
        };
    }
    private static void coordinates(Player player, String key, BlockPos pos) {
        player.displayClientMessage(Component.translatable(key, pos.getX(), pos.getY(), pos.getZ()), false);
    }
}
