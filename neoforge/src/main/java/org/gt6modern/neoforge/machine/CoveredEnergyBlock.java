// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;

/** Shared cover bridges only; each endpoint retains its own owner, state and ticker. */
public abstract class CoveredEnergyBlock extends BaseEntityBlock {
    protected CoveredEnergyBlock(BlockBehaviour.Properties properties) { super(properties); }
    public abstract MachineCatalogEntry entry();
    protected abstract CoveredEnergyBlockEntity coverHost(Level level, BlockPos pos);
    protected boolean allowsInteraction(Level level, BlockPos pos) { return true; }
    protected ItemInteractionResult useHostTool(net.minecraft.world.item.ItemStack stack, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state,
        Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!allowsInteraction(level, pos) || !authorized(level, pos, player, hit, stack)) return ItemInteractionResult.FAIL;
        ItemInteractionResult coverResult = SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (coverResult != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return coverResult;
        }
        ItemInteractionResult result = useHostTool(stack, level, pos, player, hand, hit);
        if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return result;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        if (!allowsInteraction(level, pos) || !authorized(level, pos, player, hit, net.minecraft.world.item.ItemStack.EMPTY))
            return net.minecraft.world.InteractionResult.FAIL;
        net.minecraft.world.InteractionResult coverResult =
            SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (coverResult != net.minecraft.world.InteractionResult.PASS) {
            return coverResult;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    // All cover kinds share this authority boundary; individual cover handlers do not
    // consistently check generic install, empty-hand toggle, or sneak-removal rights.
    private static boolean authorized(Level level, BlockPos pos, Player player, BlockHitResult hit,
        net.minecraft.world.item.ItemStack stack) {
        return level.isClientSide || player.level() == level && !player.isSpectator() && player.mayBuild()
            && level.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), stack);
    }

    @Override
    public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        Direction direction) {
        if (level instanceof Level actualLevel
            && actualLevel.getBlockEntity(pos) instanceof CoveredEnergyBlockEntity host
            && host.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.weakSignal(actualLevel, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        return super.getSignal(state, level, pos, direction);
    }

    @Override
    protected int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level,
        BlockPos pos, Direction direction) {
        if (level instanceof Level actualLevel
            && actualLevel.getBlockEntity(pos) instanceof CoveredEnergyBlockEntity host
            && host.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.strongSignal(actualLevel, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        return super.getDirectSignal(state, level, pos, direction);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return entry() != null || super.isSignalSource(state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
        BlockPos fromPos, boolean isMoving) {
        // A neighbouring signal change can alter an installed Redstone Machine Switch
        // command; reapply it immediately on the server.
        CoveredEnergyBlockEntity converter = coverHost(level, pos);
        if (!level.isClientSide && converter != null) {
            converter.refreshMachineControl();
        }
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        CoveredEnergyBlockEntity converter = coverHost(level, pos);
        if (!state.is(newState.getBlock())
            && !level.isClientSide
            && converter != null) {
            SideAttachmentInteractions.dropCovers(level, pos, converter.attachments());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
