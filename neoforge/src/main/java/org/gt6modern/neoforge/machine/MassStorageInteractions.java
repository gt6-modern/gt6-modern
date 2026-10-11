// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;

/**
 * Interaction helper for Mass Storage machines.
 *
 * <p>Basic front click only. Invoked after {@code SideAttachmentInteractions} so
 * installed covers keep interaction priority, and before other machine families.</p>
 *
 * <p>Server behavior mirrors legacy {@code MultiTileEntityMassStorage}
 * {@code onBlockActivated3}: the front face is split into a 16x16 local panel.
 * A central column (u in [4,12]/16) with v &gt;= 6/16 with a present filter inserts the
 * whole player main inventory (36 slots, armor/offhand excluded). Six side buttons
 * (u in [1,3]/16 or [13,15]/16 across v bands [6,8], [9,11], [12,14]) extract a
 * fixed amount from the runtime when a filter is present, even while holding an
 * item. A held non-empty stack otherwise inserts into the runtime. Empty hand in
 * the central column inserts compatible main-inventory stacks.</p>
 *
 * <p>See legacy {@code MassStorage241-339} and {@code allowInsertion667-670}.</p>
 */
final class MassStorageInteractions {

    /** Legacy face panel divisions per axis. */
    private static final int PANEL = 16;
    /** Outer panel bounds: valid face clicks live in closed [1/16, 15/16] per axis. */
    private static final double PANEL_MIN = 1 / (double) PANEL;
    private static final double PANEL_MAX = 15 / (double) PANEL;
    /** Legacy bulk insert button: central column, lower band. */
    private static final int BULK_U_MIN = 4;
    private static final int BULK_U_MAX = 12;
    private static final int BULK_V_MIN = 6;

    private MassStorageInteractions() {
    }

    static InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        CatalogMassStorageRuntime runtime = machine.massStorage();
        if (runtime == null) {
            return InteractionResult.PASS;
        }
        Direction front = state.getValue(HorizontalDirectionalBlock.FACING);
        if (hit.getDirection() != front) {
            return InteractionResult.PASS;
        }
        if (machine.attachments()
                .attachment(AttachmentDirections.attachmentSide(front)).isPresent()) {
            return InteractionResult.PASS;
        }
        // Empty main hand only; a non-empty held stack is handled by useItemOn.
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        double[] uv = faceCoordinates(front, pos, hit.getLocation());
        double u = uv[0];
        double v = uv[1];
        if (u < PANEL_MIN || u > PANEL_MAX || v < PANEL_MIN || v > PANEL_MAX) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if ((runtime.mode() & MassStorageState.MODE_SEALED) != 0) {
            return InteractionResult.PASS;
        }
        if (!machine.canUseStorage(player)) {
            return InteractionResult.PASS;
        }
        MassStorageRemoval removal = machine.massStorageRemoval();
        if (removal == null || removal.removed()) {
            return InteractionResult.PASS;
        }

        try {
            runtime.normalize();

            if (runtime.filterStack().isEmpty()) {
                // No filter: the machine cannot insert and never bootstraps bulk.
                return InteractionResult.SUCCESS;
            }

            if (u >= BULK_U_MIN / (double) PANEL && u <= BULK_U_MAX / (double) PANEL
                    && v >= BULK_V_MIN / (double) PANEL) {
                boolean changed = insertMainInventory(runtime, player);
                if (changed) {
                    sync(player);
                }
                return InteractionResult.SUCCESS;
            }

            int amount = buttonAmount(u, v);
            if (amount > 0) {
                int desired = amount;
                while (desired > 0) {
                    ItemStack template = runtime.filterStack();
                    if (template.isEmpty()) {
                        break;
                    }
                    int request = Math.min(desired,
                            Math.max(1, template.getMaxStackSize()));
                    ItemStack taken = runtime.extract(request, false);
                    if (taken.isEmpty()) {
                        break;
                    }
                    drop(pos, front, level, taken);
                    desired -= taken.getCount();
                }
                return InteractionResult.SUCCESS;
            }

            // Valid no-op click on the face: consume the action.
            return InteractionResult.SUCCESS;
        } finally {
            runtime.normalize();
        }
    }

    static ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                           BlockPos pos, Player player, InteractionHand hand,
                                           BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        CatalogMassStorageRuntime runtime = machine.massStorage();
        if (runtime == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        stack = player.getItemInHand(hand);
        // Empty hand must fall through to useWithoutItem exactly once.
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Direction front = state.getValue(HorizontalDirectionalBlock.FACING);
        if (hit.getDirection() != front) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (machine.attachments()
                .attachment(AttachmentDirections.attachmentSide(front)).isPresent()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        double[] uv = faceCoordinates(front, pos, hit.getLocation());
        double u = uv[0];
        double v = uv[1];
        if (u < PANEL_MIN || u > PANEL_MAX || v < PANEL_MIN || v > PANEL_MAX) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Client valid held-item click predicts success without inspecting
        // unsynced mode/count or mutating anything.
        if (level.isClientSide) {
            return ItemInteractionResult.sidedSuccess(true);
        }
        if ((runtime.mode() & MassStorageState.MODE_SEALED) != 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!machine.canUseStorage(player)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        MassStorageRemoval removal = machine.massStorageRemoval();
        if (removal == null || removal.removed()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }


        try {
            runtime.normalize();

            // Side buttons take priority over a held item.
            if (!runtime.filterStack().isEmpty() && buttonAmount(u, v) > 0) {
                int desired = buttonAmount(u, v);
                while (desired > 0) {
                    ItemStack template = runtime.filterStack();
                    if (template.isEmpty()) {
                        break;
                    }
                    int request = Math.min(desired,
                            Math.max(1, template.getMaxStackSize()));
                    ItemStack taken = runtime.extract(request, false);
                    if (taken.isEmpty()) {
                        break;
                    }
                    drop(pos, front, level, taken);
                    desired -= taken.getCount();
                }
                return ItemInteractionResult.SUCCESS;
            }

            ItemStack remainder = runtime.insert(stack, false);
            if (remainder.getCount() != stack.getCount()) {
                if (remainder.isEmpty()) {
                    stack.setCount(0);
                } else {
                    stack.setCount(remainder.getCount());
                }
                sync(player);
            }
            return ItemInteractionResult.SUCCESS;
        } finally {
            runtime.normalize();
        }
    }

    /**
     * Legacy six-button amount lookup. Left column u in [1,3]/16, right column
     * u in [13,15]/16. Rows: v[6,8] -&gt; 8/64, v[9,11] -&gt; 4/32, v[12,14] -&gt; 1/16.
     * Returns 0 when the click is not a button.
     */
    private static int buttonAmount(double u, double v) {
        boolean left = u >= 1 / (double) PANEL && u <= 3 / (double) PANEL;
        boolean right = u >= 13 / (double) PANEL && u <= 15 / (double) PANEL;
        if (!left && !right) {
            return 0;
        }
        if (v >= 6 / (double) PANEL && v <= 8 / (double) PANEL) {
            return left ? 8 : 64;
        }
        if (v >= 9 / (double) PANEL && v <= 11 / (double) PANEL) {
            return left ? 4 : 32;
        }
        if (v >= 12 / (double) PANEL && v <= 14 / (double) PANEL) {
            return left ? 1 : 16;
        }
        return 0;
    }

    /**
     * Legacy bulk insert: iterate exactly the 36 player main-inventory slots in
     * order, inserting compatible stacks and respecting capacity. Armor and
     * offhand are excluded. Returns true when anything changed.
     *
     * <p>Legacy allowInsertion667-670 via getUnitAmount630-632: an inexactly
     * matching form is eligible only while its pending partial units are below
     * the form's full unit count, so a partial conversion in progress does not
     * swallow later exact stacks.</p>
     */
    private static boolean insertMainInventory(CatalogMassStorageRuntime runtime,
                                               Player player) {
        boolean changed = false;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack candidate = inventory.items.get(slot);
            if (candidate.isEmpty()) {
                continue;
            }
            ItemStack filter = runtime.filterStack();
            if (filter.isEmpty()) {
                break;
            }
            boolean eligible;
            if (ItemStack.isSameItemSameComponents(filter, candidate)) {
                eligible = true;
            } else if (MassStorageForms.compatible(filter, candidate)) {
                long formUnits = MassStorageForms.describe(filter)
                        .map(MassStorageForms.Form::units)
                        .orElse(0L);
                eligible = runtime.partialUnits() < formUnits;
            } else {
                eligible = false;
            }
            if (!eligible) {
                continue;
            }
            ItemStack remainder = runtime.insert(candidate, false);
            if (remainder.isEmpty()) {
                inventory.items.set(slot, ItemStack.EMPTY);
                changed = true;
                continue;
            }
            if (remainder.getCount() < candidate.getCount()) {
                inventory.items.set(slot, remainder);
                changed = true;
                continue;
            }
            // Eligible but no progress: capacity reached.
            break;
        }
        return changed;
    }

    /** Drops a stack in front of the front face with zero velocity. */
    private static void drop(BlockPos pos, Direction front, Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        Vec3 spawn = new Vec3(
                pos.getX() + 0.5 + front.getStepX(),
                pos.getY() + 0.5 + front.getStepY(),
                pos.getZ() + 0.5 + front.getStepZ());
        ItemEntity entity = new ItemEntity(level, spawn.x, spawn.y, spawn.z, stack.copy());
        entity.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(entity);
    }

    /** Full inventory sync after actual inventory changes. */
    private static void sync(Player player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
    }

    /**
     * Converts a world hit location into local u/v face coordinates using the
     * legacy {@code UT.Code.getFacingCoordsClicked} convention, clamped to
     * [0, 0.99] per axis and not quantized:
     * NORTH=(1-x,1-y), SOUTH=(x,1-y), WEST=(z,1-y), EAST=(1-z,1-y).
     */
    private static double[] faceCoordinates(Direction front, BlockPos pos, Vec3 location) {
        double x = location.x - pos.getX();
        double y = location.y - pos.getY();
        double z = location.z - pos.getZ();
        double oneMinusY = clampFace(1.0 - y);
        return switch (front) {
            case NORTH -> new double[] {clampFace(1.0 - x), oneMinusY};
            case SOUTH -> new double[] {clampFace(x), oneMinusY};
            case WEST -> new double[] {clampFace(z), oneMinusY};
            case EAST -> new double[] {clampFace(1.0 - z), oneMinusY};
            default -> new double[] {0.0, 0.0};
        };
    }

    private static double clampFace(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 0.99) {
            return 0.99;
        }
        return value;
    }
}
