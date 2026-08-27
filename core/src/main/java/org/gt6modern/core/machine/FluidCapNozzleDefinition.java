// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Map;

/** Exact metadata for legacy {@code MultiTileEntityFluidCapNozzle} rows 2129--2134. */
public record FluidCapNozzleDefinition(int legacyId, String material, boolean acidProof, boolean magicProof) {
    private static final Map<Integer, FluidCapNozzleDefinition> BY_LEGACY_ID = Map.of(
        32059, new FluidCapNozzleDefinition(32059, "plastic", false, false),
        32058, new FluidCapNozzleDefinition(32058, "steel", false, false),
        32060, new FluidCapNozzleDefinition(32060, "stainless_steel", true, false),
        32061, new FluidCapNozzleDefinition(32061, "tungsten", true, true),
        32082, new FluidCapNozzleDefinition(32082, "tantalum_hafnium_carbide", false, true),
        32062, new FluidCapNozzleDefinition(32062, "adamantium", true, true)
    );

    public FluidCapNozzleDefinition {
        if (legacyId <= 0) throw new IllegalArgumentException("legacyId must be positive");
        if (material == null || material.isBlank()) throw new IllegalArgumentException("material must not be blank");
    }

    public static FluidCapNozzleDefinition forLegacyId(int legacyId) {
        FluidCapNozzleDefinition definition = BY_LEGACY_ID.get(legacyId);
        if (definition == null) throw new IllegalArgumentException("Not a fluid cap nozzle: " + legacyId);
        return definition;
    }

    public static Map<Integer, FluidCapNozzleDefinition> allByLegacyId() {
        return BY_LEGACY_ID;
    }
}
