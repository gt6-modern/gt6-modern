// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Declarative description of one multiblock shape: the set of required cells
 * in controller-relative definition space, plus the interior cell that must
 * in controller-relative definition space, plus the interior cell that must
 * be air. Legacy fails the structure check while that cell is occupied and only
 * calls setBlockToAir on a cell that is already air (a no-op), so it never
 * clears an obstruction.
 *
 * <p>Legacy anchor: every {@code gregtech.tileentity.multiblocks.*} class
 * implements {@code checkStructure2} as a hand-written triple loop over fixed
 * offsets around a facing-relative center, calling
 * {@code checkAndSetTarget} per cell. This record extracts that loop into
 * data so individual structures become small definitions instead of classes.</p>
 */
public record MultiblockStructureDefinition(
        String id,
        String translationKey,
        int centerX,
        int centerY,
        int centerZ,
        List<MultiblockPartSpec> parts) {

    public MultiblockStructureDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(translationKey, "translationKey");
        parts = List.copyOf(parts);
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("structure must define at least one cell: " + id);
        }
        Map<Long, MultiblockPartSpec> seen = new LinkedHashMap<>();
        for (MultiblockPartSpec spec : parts) {
            if (seen.put(key(spec.dx(), spec.dy(), spec.dz()), spec) != null) {
                throw new IllegalArgumentException("duplicate cell " + spec.dx() + "," + spec.dy() + "," + spec.dz() + " in " + id);
            }
        }
    }

    private static long key(int dx, int dy, int dz) {
        return ((long) dx & 0xFFFL) | (((long) dy & 0xFFFL) << 12) | (((long) dz & 0xFFFL) << 24);
    }

    /** Inclusive controller-relative interior bounds, used for the legacy {@code isInsideStructure} membership test. */
    public boolean contains(int dx, int dy, int dz) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (MultiblockPartSpec spec : parts) {
            minX = Math.min(minX, spec.dx());
            minY = Math.min(minY, spec.dy());
            minZ = Math.min(minZ, spec.dz());
            maxX = Math.max(maxX, spec.dx());
            maxY = Math.max(maxY, spec.dy());
            maxZ = Math.max(maxZ, spec.dz());
        }
        return dx >= minX && dx <= maxX && dy >= minY && dy <= maxY && dz >= minZ && dz <= maxZ;
    }

    public MultiblockPartSpec cellAt(int dx, int dy, int dz) {
        for (MultiblockPartSpec spec : parts) {
            if (spec.dx() == dx && spec.dy() == dy && spec.dz() == dz) {
                return spec;
            }
        }
        return null;
    }

    /**
     * Builds a hollow box of machine parts with one interior air cell, the
     * dominant legacy shape family (Coke Oven 3x3x3, Distillery column
     * shells, Large Boiler boxes, ...). The controller cell is included.
     */
    public static MultiblockStructureDefinition hollowBox(
            String id, String translationKey, String machineFamilyId,
            int centerX, int centerY, int centerZ,
            int halfX, int halfY, int halfZFrom, int halfZTo) {
        var parts = new java.util.ArrayList<MultiblockPartSpec>();
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dy = -halfY; dy <= halfY; dy++) {
                for (int dz = halfZFrom; dz <= halfZTo; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        parts.add(MultiblockPartSpec.controller(0, 0, 0));
                    } else if (dx == centerX && dy == centerY && dz == centerZ) {
                        parts.add(MultiblockPartSpec.air(dx, dy, dz));
                    } else {
                        parts.add(MultiblockPartSpec.part(dx, dy, dz, machineFamilyId));
                    }
                }
            }
        }
        return new MultiblockStructureDefinition(id, translationKey, centerX, centerY, centerZ, parts);
    }

    /**
     * Hollow box whose part cells must be one specific casing machine legacy
     * id (G08/E09 review: e.g. the Coke Oven requires fire bricks, MTE 18000,
     * not any multiblock_part family machine).
     */
    public static MultiblockStructureDefinition hollowBox(
            String id, String translationKey, String machineFamilyId, int requiredLegacyId,
            int centerX, int centerY, int centerZ,
            int halfX, int halfY, int halfZFrom, int halfZTo) {
        var parts = new java.util.ArrayList<MultiblockPartSpec>();
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dy = -halfY; dy <= halfY; dy++) {
                for (int dz = halfZFrom; dz <= halfZTo; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        parts.add(MultiblockPartSpec.controller(0, 0, 0));
                    } else if (dx == centerX && dy == centerY && dz == centerZ) {
                        parts.add(MultiblockPartSpec.air(dx, dy, dz));
                    } else {
                        parts.add(MultiblockPartSpec.casing(dx, dy, dz, machineFamilyId,
                            requiredLegacyId, MultiblockPartSpec.MODE_DEFAULT));
                    }
                }
            }
        }
        return new MultiblockStructureDefinition(id, translationKey, centerX, centerY, centerZ, parts);
    }
}
