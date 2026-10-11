// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * Pure geometry + server-side mutation helpers for the B04 sensor panel.
 *
 * <p>Click coordinates reproduce the legacy {@code getFacingCoordsClicked}
 * interpretation for any clicked face: raw block-local x/y/z are converted to
 * face-local {@code u}/{@code v} in {@code [0.0, 0.99]} with clamping applied
 * inside {@code faceLocal}, then the inclusive legacy button/display bounds are
 * applied.</p>
 */
public final class SensorPanelInteractions {
    private static final double U_MIN = 2.0 / 16.0;
    private static final double U_MAX = 14.0 / 16.0;
    private static final double V_DISPLAY_MIN = 2.0 / 16.0;
    private static final double V_DISPLAY_MAX = 4.0 / 16.0;
    private static final double V_ROW_LARGE_MIN = 6.0 / 16.0;
    private static final double V_ROW_LARGE_MAX = 8.0 / 16.0;
    private static final double V_ROW_MEDIUM_MIN = 9.0 / 16.0;
    private static final double V_ROW_MEDIUM_MAX = 11.0 / 16.0;
    private static final double V_ROW_SMALL_MIN = 12.0 / 16.0;
    private static final double V_ROW_SMALL_MAX = 14.0 / 16.0;
    private static final double U_LEFT_MIN = 9.0 / 16.0;
    private static final double U_LEFT_MAX = 11.0 / 16.0;
    private static final double U_RIGHT_MIN = 12.0 / 16.0;
    private static final double U_RIGHT_MAX = 14.0 / 16.0;

    private SensorPanelInteractions() { }

    /**
     * Empty-hand interaction. Only the sensor front face is consumed; only
     * comparator-style setpoint buttons mutate the set point. No empty-hand
     * mode cycling is performed.
     */
    public static InteractionResult useWithoutItem(Level level, BlockPos pos, Player player,
        BlockHitResult hit, MachineBlockEntity machine) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(hit, "hit");
        Objects.requireNonNull(machine, "machine");

        if (hit.getDirection() != machine.sensorFrontFacing()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!hasServerPermission(level, pos, player, hit, ItemStack.EMPTY)) {
            return InteractionResult.PASS;
        }

        SensorState state = machine.sensorState();
        SensorMode mode = state.mode();
        if (mode != SensorMode.GREATER && mode != SensorMode.EQUAL
            && mode != SensorMode.SMALLER && mode != SensorMode.SCALE) {
            return InteractionResult.SUCCESS;
        }

        Vec3 raw = rawCoordinates(hit);
        int delta = buttonDelta(hit.getDirection(), raw.x, raw.y, raw.z, state.hexadecimal());
        if (delta == 0) {
            return InteractionResult.SUCCESS;
        }

        state.adjustSetPoint(delta);
        machine.sensorPanelChanged(false);
        return InteractionResult.SUCCESS;
    }

    /**
     * Tool interaction. Recognizes the actual tool actions screwdriver, wrench,
     * monkeywrench and softhammer; unknown tools pass. Tool wear is only charged
     * after geometric permission and only when the action actually mutates state.
     */
    public static ItemInteractionResult useItemOn(ItemStack stack, Level level, BlockPos pos,
        Player player, BlockHitResult hit, MachineBlockEntity machine) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(hit, "hit");
        Objects.requireNonNull(machine, "machine");

        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Optional<ToolItemState> toolState = ToolItemStateAdapter.read(stack);
        if (toolState.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (ToolItemStateAdapter.supportsAction(stack, "screwdriver")) {
            return handleScrewdriver(stack, level, pos, player, hit, machine);
        }
        if (ToolItemStateAdapter.supportsAction(stack, "wrench")) {
            return handleWrench(stack, level, pos, player, hit, machine, false);
        }
        if (ToolItemStateAdapter.supportsAction(stack, "monkeywrench")) {
            return handleWrench(stack, level, pos, player, hit, machine, true);
        }
        if (ToolItemStateAdapter.supportsAction(stack, "softhammer")) {
            return handleSoftHammer(stack, level, pos, player, hit, machine);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static ItemInteractionResult handleScrewdriver(ItemStack stack, Level level, BlockPos pos,
        Player player, BlockHitResult hit, MachineBlockEntity machine) {
        Direction side = hit.getDirection();
        Vec3 raw = rawCoordinates(hit);
        boolean display = hitsDisplay(side, raw.x, raw.y, raw.z);
        int delta = buttonDelta(side, raw.x, raw.y, raw.z, machine.sensorState().hexadecimal());

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!hasServerPermission(level, pos, player, hit, stack)) {
            return ItemInteractionResult.FAIL;
        }

        SensorState state = machine.sensorState();
        if (display) {
            Optional<ToolItemState> prepared = prepareUse(stack, "screwdriver", 10000L, player);
            if (prepared.isEmpty()) {
                return ItemInteractionResult.FAIL;
            }
            state.toggleHexadecimal();
            ToolItemStateAdapter.write(stack, prepared.get());
            player.getInventory().setChanged();
            machine.sensorPanelChanged(false);
            return ItemInteractionResult.SUCCESS;
        }
        if (delta != 0) {
            Optional<ToolItemState> prepared = prepareUse(stack, "screwdriver", 1000L, player);
            if (prepared.isEmpty()) {
                return ItemInteractionResult.FAIL;
            }
            state.setAveragingLength(state.averagingLength() + delta);
            ToolItemStateAdapter.write(stack, prepared.get());
            player.getInventory().setChanged();
            machine.sensorPanelChanged(false);
            return ItemInteractionResult.SUCCESS;
        }

        Optional<ToolItemState> prepared = prepareUse(stack, "screwdriver", 10000L, player);
        if (prepared.isEmpty()) {
            return ItemInteractionResult.FAIL;
        }
        int before = state.redstone();
        state.cycleMode();
        ToolItemStateAdapter.write(stack, prepared.get());
        player.getInventory().setChanged();
        machine.sensorPanelChanged(before != state.redstone());
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult handleWrench(ItemStack stack, Level level, BlockPos pos,
        Player player, BlockHitResult hit, MachineBlockEntity machine, boolean monkey) {
        Direction front = machine.sensorFrontFacing();
        Vec3 raw = rawCoordinates(hit);
        Direction target = wrenchTarget(hit.getDirection(), raw.x, raw.y, raw.z);
        if (target == null || (monkey && target == front)) {
            return ItemInteractionResult.FAIL;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!hasServerPermission(level, pos, player, hit, stack)) {
            return ItemInteractionResult.FAIL;
        }

        String action = monkey ? "monkeywrench" : "wrench";
        Optional<ToolItemState> prepared = prepareUse(stack, action, 10000L, player);
        if (prepared.isEmpty()) {
            return ItemInteractionResult.FAIL;
        }

        if (monkey) {
            machine.setSensorFacings(front, target);
        } else {
            machine.setSensorFacings(target, target.getOpposite());
        }
        ToolItemStateAdapter.write(stack, prepared.get());
        player.getInventory().setChanged();
        machine.sensorPanelChanged(true);
        return ItemInteractionResult.SUCCESS;
    }

    private static ItemInteractionResult handleSoftHammer(ItemStack stack, Level level, BlockPos pos,
        Player player, BlockHitResult hit, MachineBlockEntity machine) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!hasServerPermission(level, pos, player, hit, stack)) {
            return ItemInteractionResult.FAIL;
        }
        Optional<ToolItemState> prepared = prepareUse(stack, "softhammer", 10000L, player);
        if (prepared.isEmpty()) {
            return ItemInteractionResult.FAIL;
        }
        machine.sensorState().reset();
        ToolItemStateAdapter.write(stack, prepared.get());
        player.getInventory().setChanged();
        machine.sensorPanelChanged(true);
        return ItemInteractionResult.SUCCESS;
    }

    private static Optional<ToolItemState> prepareUse(ItemStack stack, String action, long work, Player player) {
        return ToolItemStateAdapter.prepareUse(stack, action, work, player.level().random);
    }

    private static boolean hasServerPermission(Level level, BlockPos pos, Player player,
        BlockHitResult hit, ItemStack stack) {
        if (player.isSpectator()) {
            return false;
        }
        if (!player.mayBuild()) {
            return false;
        }
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        return player.mayUseItemAt(pos, hit.getDirection(), stack);
    }

    /** Raw block-local hit coordinates; face conversion happens in the geometry helpers. */
    static Vec3 rawCoordinates(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Vec3 location = hit.getLocation();
        return new Vec3(location.x - pos.getX(), location.y - pos.getY(), location.z - pos.getZ());
    }

    /**
     * Face-local {@code u}/{@code v} in {@code [0.0, 0.99]}, matching the legacy
     * {@code UT.Code.getFacingCoordsClicked} switch exactly (clamp also inside the
     * inversion-affected axes).
     */
    private static double[] faceLocal(Direction side, double x, double y, double z) {
        switch (side) {
            case DOWN:   return new double[] {clamp01(x), clamp01(1.0 - z)};
            case UP:     return new double[] {clamp01(x), clamp01(z)};
            case NORTH:  return new double[] {clamp01(1.0 - x), clamp01(1.0 - y)};
            case SOUTH:  return new double[] {clamp01(x), clamp01(1.0 - y)};
            case WEST:   return new double[] {clamp01(z), clamp01(1.0 - y)};
            case EAST:   return new double[] {clamp01(1.0 - z), clamp01(1.0 - y)};
            default:     return new double[] {0.5, 0.5};
        }
    }

    private static double clamp01(double value) {
        return Double.isFinite(value) ? Math.min(0.99, Math.max(0.0, value)) : 0.0;
    }

    private static int columnStep(double u, int magnitude) {
        if (u >= U_LEFT_MIN && u <= U_LEFT_MAX) {
            return -magnitude;
        }
        if (u >= U_RIGHT_MIN && u <= U_RIGHT_MAX) {
            return magnitude;
        }
        return 0;
    }

    /**
     * Returns the signed set point delta for the clicked face-local point, or 0
     * when no comparator button was hit. The hex flag selects the legacy
     * 256/16/1 versus 100/10/1 button steps.
     */
    public static int buttonDelta(Direction side, double x, double y, double z, boolean hex) {
        double[] local = faceLocal(side, x, y, z);
        double u = local[0];
        double v = local[1];
        if (u < U_MIN || u > U_MAX) {
            return 0;
        }
        int large = hex ? 256 : 100;
        int medium = hex ? 16 : 10;
        if (v >= V_ROW_LARGE_MIN && v <= V_ROW_LARGE_MAX) {
            return columnStep(u, large);
        }
        if (v >= V_ROW_MEDIUM_MIN && v <= V_ROW_MEDIUM_MAX) {
            return columnStep(u, medium);
        }
        if (v >= V_ROW_SMALL_MIN && v <= V_ROW_SMALL_MAX) {
            return columnStep(u, 1);
        }
        return 0;
    }

    /** True when the face-local point falls inside the inclusive display rectangle (u2..14, v2..4). */
    public static boolean hitsDisplay(Direction side, double x, double y, double z) {
        double[] local = faceLocal(side, x, y, z);
        double u = local[0];
        double v = local[1];
        return u >= U_MIN && u <= U_MAX && v >= V_DISPLAY_MIN && v <= V_DISPLAY_MAX;
    }

    /**
     * Resolves the wrench target face using the legacy raw block-local 0.25/0.75
     * quadrant rules. Returns null when the hit has no determinable target
     * (legacy SIDE_INVALID; represented by an unmapped direction).
     */
    public static Direction wrenchTarget(Direction side, double x, double y, double z) {
        switch (side) {
            case DOWN:
            case UP:
                if (x < 0.25) return (z < 0.25 || z > 0.75) ? side.getOpposite() : Direction.WEST;
                if (x > 0.75) return (z < 0.25 || z > 0.75) ? side.getOpposite() : Direction.EAST;
                if (z < 0.25) return Direction.NORTH;
                if (z > 0.75) return Direction.SOUTH;
                return side;
            case NORTH:
            case SOUTH:
                if (x < 0.25) return (y < 0.25 || y > 0.75) ? side.getOpposite() : Direction.WEST;
                if (x > 0.75) return (y < 0.25 || y > 0.75) ? side.getOpposite() : Direction.EAST;
                if (y < 0.25) return Direction.DOWN;
                if (y > 0.75) return Direction.UP;
                return side;
            case WEST:
            case EAST:
                if (z < 0.25) return (y < 0.25 || y > 0.75) ? side.getOpposite() : Direction.NORTH;
                if (z > 0.75) return (y < 0.25 || y > 0.75) ? side.getOpposite() : Direction.SOUTH;
                if (y < 0.25) return Direction.DOWN;
                if (y > 0.75) return Direction.UP;
                return side;
            default:
                return null;
        }
    }
}
