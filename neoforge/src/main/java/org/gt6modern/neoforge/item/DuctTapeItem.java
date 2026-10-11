// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.neoforge.machine.SensorPanelInteractions;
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
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.neoforge.machine.MassStorageDisplayState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.core.machine.storage.MassStorageCoverToolRouting;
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
        if (player == null || stack.getCount() != 1) return InteractionResult.PASS;
        if (DuctTapeStateAdapter.profile(stack).isEmpty()) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!player.mayUseItemAt(pos, side, stack)) return InteractionResult.PASS;

        if (level.isClientSide()) {
            return predictClient(context, stack, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        boolean creative = player.getAbilities().instabuild;

        // Full -> used transmutation happens before target attempt, even on failure.
        ItemStack used = DuctTapeStateAdapter.initializeForUse(stack);
        if (used != stack) {
            player.setItemInHand(context.getHand(), used);
            stack = used;
        }

        int remaining = DuctTapeStateAdapter.remaining(stack);
        Vec3 rawHit = context.getClickLocation();
        long work = trySealMass(level, pos, side, player, stack, rawHit,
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
     * Client-side prediction of whether the seal would succeed. Read-only: uses the
     * client display projection and visible attachment visuals, never authoritative
     * runtime state, and performs no mutation or inventory synchronization.
     */
    private boolean predictClient(UseOnContext context, ItemStack stack, Player player) {
        Level level = context.getLevel();
        if (player.isSpectator()) return false;
        if (!player.mayBuild()) return false;
        if (!level.mayInteract(player, context.getClickedPos())) return false;

        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!level.hasChunkAt(pos)) return false;
        if (obstructed(level, pos, side, player)) return false;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) return false;
        if (machine.isRemoved()) return false;

        MassStorageDisplayState display = machine.massStorageDisplay();
        if (display == null) return false;

        Map<AttachmentSide, AttachmentVisual> visuals = machine.attachments().visibleVisuals(true);
        return predictsVisibleSeal(stack, player.getAbilities().instabuild, display,
            side, pos, context.getClickLocation(), visuals);
    }

    static boolean predictsSeal(ItemStack stack, boolean creative, MassStorageDisplayState display, AttachmentId coverId) {
        if (stack.getCount() != 1) return false;
        var profile = DuctTapeStateAdapter.profile(stack);
        if (profile.isEmpty()) return false;
        if (display == null) return false;
        if (display.sealed()) return false;
        ItemStack filter = display.filterStack();
        if (filter == null || filter.isEmpty()) return false;
        if (MassStorageCoverToolRouting.route(coverId, "ducttape") != MassStorageCoverToolRouting.Route.HOST) {
            return false;
        }
        long available = creative ? profile.get().capacity() : DuctTapeStateAdapter.remaining(stack);
        return display.whole() <= available;
    }


    /**
     * Attempts to seal the mass storage at {@code pos}. Returns the long work
     * consumed, or {@code 0} when the target is invalid or the tape is insufficient.
     */
    private long trySealMass(Level level, BlockPos pos, Direction side, Player player, ItemStack stack, Vec3 rawHit, long uses) {
        if (obstructed(level, pos, side, player)) return 0L;
        if (!level.hasChunkAt(pos)) return 0L;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) return 0L;
        if (!machine.canUseStorage(player)) return 0L;
        AttachmentSide clickedSide = AttachmentDirections.attachmentSide(side);
        AttachmentId clickedId = machine.attachments().attachment(clickedSide).map(a -> a.id()).orElse(null);
        Direction target = SensorPanelInteractions.wrenchTarget(side,
            rawHit.x - pos.getX(), rawHit.y - pos.getY(), rawHit.z - pos.getZ());
        AttachmentSide selectedSide = AttachmentDirections.attachmentSide(target);
        AttachmentId selectedId = machine.attachments().attachment(selectedSide).map(a -> a.id()).orElse(null);
        MassStorageCoverToolRouting.Selection selection =
            tapeSelection(clickedSide, selectedSide, clickedId, selectedId);
        if (selection.route() != MassStorageCoverToolRouting.Route.HOST) {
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

    static MassStorageCoverToolRouting.Selection tapeSelection(AttachmentSide clickedSide,
                                                               AttachmentSide selectedSide,
                                                               AttachmentId clickedId,
                                                               AttachmentId selectedId) {
        if (org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.id().equals(clickedId)) {
            return MassStorageCoverToolRouting.controllerRoute(clickedSide, clickedSide, selectedSide, selectedId, "ducttape");
        }
        return new MassStorageCoverToolRouting.Selection(MassStorageCoverToolRouting.route(clickedId, "ducttape"), clickedSide, clickedSide);
    }


    /**
     * Client-side prediction using the visible visual snapshot: resolves the
     * wrench target from the raw hit coordinates, routes via tapeSelection, and
     * only then applies the state/balance predicate.
     */
    static boolean predictsVisibleSeal(ItemStack stack, boolean creative,
        MassStorageDisplayState display, Direction clickedFace, BlockPos pos, Vec3 rawHit,
        Map<AttachmentSide, AttachmentVisual> visuals) {
        AttachmentSide clickedSide = AttachmentDirections.attachmentSide(clickedFace);
        AttachmentVisual clickedVisual = visuals.get(clickedSide);
        AttachmentId clickedId = clickedVisual == null ? null : clickedVisual.id();
        Direction target = SensorPanelInteractions.wrenchTarget(clickedFace,
            rawHit.x - pos.getX(), rawHit.y - pos.getY(), rawHit.z - pos.getZ());
        AttachmentSide selectedSide = AttachmentDirections.attachmentSide(target);
        AttachmentVisual selectedVisual = visuals.get(selectedSide);
        AttachmentId selectedId = selectedVisual == null ? null : selectedVisual.id();
        MassStorageCoverToolRouting.Selection selection =
            tapeSelection(clickedSide, selectedSide, clickedId, selectedId);
        if (selection.route() != MassStorageCoverToolRouting.Route.HOST) {
            return false;
        }
        return predictsSeal(stack, creative, display, null);
    }
}