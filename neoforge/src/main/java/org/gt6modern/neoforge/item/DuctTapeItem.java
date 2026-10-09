// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.neoforge.machine.MassStorageCoverToolRouting;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * B04 duct tape item: seals a mass-storage machine in place.
 *
 * <p>Server-only first-use behavior. Full tape stacks are transmuted onto the used
 * variant before any target interaction so that a failed seal still consumes the
 * conversion. Remaining uses live in the {@code TAPE_REMAINING} data component;
 * a fully exhausted stack is shrunk by one.
 */
public class DuctTapeItem extends Item {

    private static final String KEY_PREFIX = "gt6modern.mass_storage.";

    public DuctTapeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide() || player == null || stack.getCount() != 1) return InteractionResult.PASS;
        if (DuctTapeStateAdapter.profile(stack).isEmpty()) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!player.mayUseItemAt(pos, side, stack)) return InteractionResult.PASS;

        boolean creative = player.getAbilities().instabuild;

        // Full -> used transmutation happens before target attempt, even on failure.
        ItemStack used = DuctTapeStateAdapter.initializeForUse(stack);
        if (used != stack) {
            player.setItemInHand(context.getHand(), used);
            stack = used;
        }

        int remaining = DuctTapeStateAdapter.remaining(stack);
        long work = trySealMass(level, pos, side, player, stack,
            creative ? DuctTapeStateAdapter.profile(stack).get().capacity() : remaining);

        if (work > 0) {
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        int left = remaining;
        if (!creative && work > 0) {
            left = (int) Math.min(Math.max(0L, (long) remaining - work), Integer.MAX_VALUE);
        }
        DuctTapeStateAdapter.writeRemaining(stack, left);
        if (left <= 0) {
            stack.shrink(1);
        }

        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.broadcastChanges();
        return work > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /**
     * Attempts to seal the mass storage at {@code pos}. Returns the long work
     * consumed, or {@code 0} when the target is invalid or the tape is insufficient.
     */
    private long trySealMass(Level level, BlockPos pos, Direction side, Player player, ItemStack stack, long uses) {
        if (obstructed(level, pos, side, player)) return 0L;
        if (!level.hasChunkAt(pos)) return 0L;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) return 0L;
        if (!machine.canUseStorage(player)) return 0L;
        var attached = machine.attachments().attachment(AttachmentDirections.attachmentSide(side)).orElse(null);
        if (MassStorageCoverToolRouting.route(
            attached == null ? null : attached.id(),
            "ducttape") != MassStorageCoverToolRouting.Route.HOST) {
            return 0L;
        }

        CatalogMassStorageRuntime runtime = machine.massStorage();
        if (runtime == null || !runtime.canUseTools()) return 0L;

        if ((runtime.mode() & MassStorageState.MODE_SEALED) != 0) return 0L;

        ItemStack filter = runtime.filterStack();
        if (filter == null || filter.isEmpty()) return 0L;

        long whole = runtime.wholeCount();
        long available = uses;
        if (whole > available) {
            player.displayClientMessage(
                Component.translatable("message.gt6modern.mass_storage.insufficient_tape"), true);
            return 0L;
        }

        runtime.setMode(runtime.mode() | MassStorageState.MODE_SEALED);
        return Math.max(100L, whole);
    }

@Override
public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    tooltip.add(Component.translatable("tooltip.gt6modern.duct_tape.description").withStyle(ChatFormatting.GRAY));
    tooltip.add(Component.translatable("tooltip.gt6modern.duct_tape.remaining", DuctTapeStateAdapter.remaining(stack)).withStyle(ChatFormatting.GRAY));
    tooltip.add(Component.translatable("tooltip.gt6modern.duct_tape.unstackable_use").withStyle(ChatFormatting.RED));
}

    private static boolean obstructed(Level level, BlockPos pos, Direction side, Player player) {
    	if (player instanceof net.neoforged.neoforge.common.util.FakePlayer) return false;
    	BlockPos adjacent = pos.relative(side);
    	if (!level.hasChunkAt(adjacent)) return true;
    	net.minecraft.world.level.block.state.BlockState state = level.getBlockState(adjacent);
    	net.minecraft.world.level.block.Block block = state.getBlock();
    	if (block instanceof net.minecraft.world.level.block.DoorBlock
    			|| block instanceof net.minecraft.world.level.block.TrapDoorBlock
    			|| block instanceof net.minecraft.world.level.block.LadderBlock) return false;
    	net.minecraft.world.phys.shapes.VoxelShape shape = state.getCollisionShape(level, adjacent);
    	if (shape.isEmpty()) return false;
    	net.minecraft.world.phys.AABB box = shape.bounds();
    	double minX = box.minX, maxX = box.maxX;
    	double minY = box.minY, maxY = box.maxY;
    	double minZ = box.minZ, maxZ = box.maxZ;
    	switch (side) {
    	case DOWN:  return maxY > 0.75D && maxX > 0.125D && minX < 0.875D && maxZ > 0.125D && minZ < 0.875D;
    	case UP:    return minY < 0.25D && maxX > 0.125D && minX < 0.875D && maxZ > 0.125D && minZ < 0.875D;
    	case NORTH: return maxZ > 0.75D && maxX > 0.125D && minX < 0.875D && maxY > 0.125D && minY < 0.875D;
    	case SOUTH: return minZ < 0.25D && maxX > 0.125D && minX < 0.875D && maxY > 0.125D && minY < 0.875D;
    	case WEST:  return maxX > 0.75D && maxZ > 0.125D && minZ < 0.875D && maxY > 0.125D && minY < 0.875D;
    	case EAST:  return minX < 0.25D && maxZ > 0.125D && minZ < 0.875D && maxY > 0.125D && minY < 0.875D;
    	default:    return false;
    	}
    }
}