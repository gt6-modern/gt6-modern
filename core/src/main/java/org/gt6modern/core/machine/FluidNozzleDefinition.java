// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Map;

/** Exact metadata for the six legacy {@code MultiTileEntityFluidNozzle} registrations. */
public record FluidNozzleDefinition(int legacyId, String material, boolean acidProof, boolean magicProof) {
    private static final Map<Integer, FluidNozzleDefinition> BY_LEGACY_ID = Map.of(
        32747, new FluidNozzleDefinition(32747, "plastic", false, false),
        32746, new FluidNozzleDefinition(32746, "steel", false, false),
        32748, new FluidNozzleDefinition(32748, "stainless_steel", true, false),
        32749, new FluidNozzleDefinition(32749, "tungsten", true, true),
        32079, new FluidNozzleDefinition(32079, "tantalum_hafnium_carbide", false, true),
        32750, new FluidNozzleDefinition(32750, "adamantium", true, true)
    );

    public FluidNozzleDefinition {
        if (legacyId <= 0) throw new IllegalArgumentException("legacyId must be positive");
        if (material == null || material.isBlank()) throw new IllegalArgumentException("material must not be blank");
    }

    public static FluidNozzleDefinition forLegacyId(int legacyId) {
        FluidNozzleDefinition definition = BY_LEGACY_ID.get(legacyId);
        if (definition == null) throw new IllegalArgumentException("Not a fluid nozzle: " + legacyId);
        return definition;
    }

    public static Map<Integer, FluidNozzleDefinition> allByLegacyId() {
        return BY_LEGACY_ID;
    }
}
