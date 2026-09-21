// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.Objects;

/**
 * One required cell of a multiblock structure, in definition space.
 *
 * <p>Definition space is relative to the controller block; {@code +Z} points
 * along the controller's facing direction, {@code +Y} is up. The platform
 * runtime rotates offsets into world space; core logic never sees a facing.</p>
 *
 * <p>Legacy anchor (pinned 3703e403): each cell in
 * {@code ITileEntityMultiBlockController.Util.checkAndSetTarget} carries the
 * multitile part id (e.g. 18000 fire bricks) and a part design mode such as
 * {@code ONLY_ITEM_FLUID_ENERGY}, gating what the part accepts while formed.
 * The modern port keeps the (family, mode) pair semantically; the numeric
 * legacy ids are catalog data, not core constants.</p>
 */
public record MultiblockPartSpec(int dx, int dy, int dz, Kind kind, String machineFamilyId, int mode,
        Integer requiredLegacyId) {

    /** What a cell must contain for the structure to form. */
    public enum Kind {
        /** The controller itself occupies this cell; always matches. */
        CONTROLLER,
        /** Must be air at formation time (legacy {@code setBlockToAir} cell). */
        AIR,
        /** Must be a machine part of the given catalog family. */
        MACHINE_PART
    }

    /**
     * Default design mode. Legacy Coke Oven used
     * {@code ONLY_ITEM_FLUID_ENERGY}; the numeric bit values are catalog-level
     * data and are not fixed in core.
     */
    public static final int MODE_DEFAULT = 0;

    public MultiblockPartSpec {
        Objects.requireNonNull(kind, "kind");
        if (kind == Kind.MACHINE_PART) {
            Objects.requireNonNull(machineFamilyId, "machineFamilyId");
        }
        if (requiredLegacyId != null && kind != Kind.MACHINE_PART) {
            throw new IllegalArgumentException("only MACHINE_PART cells carry a casing identity");
        }
    }

    public static MultiblockPartSpec controller(int dx, int dy, int dz) {
        return new MultiblockPartSpec(dx, dy, dz, Kind.CONTROLLER, null, MODE_DEFAULT, null);
    }

    public static MultiblockPartSpec air(int dx, int dy, int dz) {
        return new MultiblockPartSpec(dx, dy, dz, Kind.AIR, null, MODE_DEFAULT, null);
    }

    public static MultiblockPartSpec part(int dx, int dy, int dz, String machineFamilyId) {
        return new MultiblockPartSpec(dx, dy, dz, Kind.MACHINE_PART, machineFamilyId, MODE_DEFAULT, null);
    }

    public static MultiblockPartSpec part(int dx, int dy, int dz, String machineFamilyId, int mode) {
        return new MultiblockPartSpec(dx, dy, dz, Kind.MACHINE_PART, machineFamilyId, mode, null);
    }

    /**
     * A MACHINE_PART cell that must be one specific casing machine (legacy
     * {@code checkAndSetTarget} passes the part multitile id, e.g. 18000 fire
     * bricks for the Coke Oven — any other multiblock_part machine must NOT
     * satisfy the cell).
     */
    public static MultiblockPartSpec casing(int dx, int dy, int dz, String machineFamilyId,
        int requiredLegacyId, int mode) {
        return new MultiblockPartSpec(dx, dy, dz, Kind.MACHINE_PART, machineFamilyId, mode,
            requiredLegacyId);
    }

    public boolean requiresAir() {
        return kind == Kind.AIR;
    }
}
