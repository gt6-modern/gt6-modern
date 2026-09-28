// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;

/**
 * Platform glue between the pure-core multiblock formation logic and the
 * NeoForge world.
 *
 * <p>Legacy anchor: {@code checkAndSetTarget} resolved cell blocks directly in
 * the world and bound parts to their controller through tile-entity targets.
 * This slice ports structure detection/verification; part binding and
 * post-formation behavior are later E09 slices. Builder-wand repair (the
 * {@code checkAndSetTarget} inventory branch) is delivered in S6 by
 * {@link org.gt6modern.neoforge.machine.BuilderWandRepair} with the pure plan
 * in core {@code BuilderWandPlan}.</p>
 */
public final class MultiblockStructureRuntime {

    public static final String TAG_FORMED_STATE = "Gt6MultiblockFormedState";

    private MultiblockStructureRuntime() {
    }

    /**
     * Rotates a definition-space offset into world space for a horizontal
     * facing. Definition {@code +Z} maps onto the facing direction.
     */
    public static BlockPos offset(BlockPos controllerPos, Direction facing, int dx, int dy, int dz) {
        int rx;
        int rz;
        switch (facing) {
            case SOUTH -> { rx = dx; rz = dz; }
            case WEST -> { rx = -dz; rz = dx; }
            case NORTH -> { rx = -dx; rz = -dz; }
            case EAST -> { rx = dz; rz = -dx; }
            default -> { rx = dx; rz = dz; }
        }
        return controllerPos.offset(rx, dy, rz);
    }

    /** Runs the pure formation check against the world. */
    public static MultiblockFormationResult check(Level level, BlockPos controllerPos, Direction facing,
                                                  MultiblockStructureDefinition definition) {
        return MultiblockFormationCheck.evaluate(definition, (dx, dy, dz, spec) ->
                classify(level, offset(controllerPos, facing, dx, dy, dz), spec));
    }

    private static MultiblockFormationResult.Material classify(Level level, BlockPos pos, MultiblockPartSpec spec) {
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            return MultiblockFormationResult.Material.AIR;
        }
        if (state.getBlock() instanceof MachineBlock machineBlock && machineBlock.entry() != null) {
            boolean familyMatch = spec.machineFamilyId() == null
                    || spec.machineFamilyId().equalsIgnoreCase(machineBlock.entry().family().name());
            // A spec with a casing identity only accepts that exact machine
            // (legacy checkAndSetTarget matches the part multitile id).
            boolean casingMatch = spec.requiredLegacyId() == null
                    || spec.requiredLegacyId() == machineBlock.entry().legacyId();
            if (familyMatch && casingMatch) {
                return MultiblockFormationResult.Material.MATCHING_PART;
            }
        }
        return MultiblockFormationResult.Material.OTHER_BLOCK;
    }

    public static CompoundTag saveFormedState(MultiblockFormedState formedState) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("v1", formedState.packed());
        return tag;
    }

    public static MultiblockFormedState loadFormedState(CompoundTag tag) {
        if (tag == null || !tag.contains("v1")) {
            return MultiblockFormedState.UNFORMED;
        }
        return MultiblockFormedState.unpack(tag.getLong("v1"));
    }
}
