// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable material/proof metadata for the six legacy {@code MultiTileEntityFluidTap}
 * registrations.  Magic proof is retained because it is a registration property, even
 * though the inspected tap activation code never consults it.
 */
public record FluidTapDefinition(
    int legacyId,
    String material,
    boolean acidProof,
    boolean magicProof
) {
    private static final Map<Integer, FluidTapDefinition> BY_LEGACY_ID = Map.of(
        32728, new FluidTapDefinition(32728, "ceramic", false, false),
        32729, new FluidTapDefinition(32729, "plastic", false, false),
        32730, new FluidTapDefinition(32730, "stainless_steel", true, false),
        32731, new FluidTapDefinition(32731, "tungsten", true, true),
        32080, new FluidTapDefinition(32080, "tantalum_hafnium_carbide", false, true),
        32732, new FluidTapDefinition(32732, "adamantium", true, true)
    );

    public FluidTapDefinition {
        if (legacyId <= 0) throw new IllegalArgumentException("legacyId must be positive");
        if (material == null || material.isBlank()) {
            throw new IllegalArgumentException("material must not be blank");
        }
    }

    public static FluidTapDefinition forLegacyId(int legacyId) {
        FluidTapDefinition definition = BY_LEGACY_ID.get(legacyId);
        if (definition == null) throw new IllegalArgumentException("Not a fluid tap: " + legacyId);
        return definition;
    }

    public static Map<Integer, FluidTapDefinition> allByLegacyId() {
        return BY_LEGACY_ID;
    }
}
