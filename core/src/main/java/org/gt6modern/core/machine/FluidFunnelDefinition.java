// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import java.util.Map;
import java.util.Objects;

/** Exact legacy fluid-funnel material metadata; magic proof is registration-only. */
public record FluidFunnelDefinition(
    int legacyId,
    String material,
    boolean acidProof,
    boolean magicProof
) {
    private static final Map<Integer, FluidFunnelDefinition> ALL = Map.of(
        32723, new FluidFunnelDefinition(32723, "ceramic", false, false),
        32724, new FluidFunnelDefinition(32724, "plastic", false, false),
        32725, new FluidFunnelDefinition(32725, "stainless_steel", true, false),
        32726, new FluidFunnelDefinition(32726, "tungsten", true, true),
        32081, new FluidFunnelDefinition(32081, "tantalum_hafnium_carbide", false, true),
        32727, new FluidFunnelDefinition(32727, "adamantium", true, true)
    );

    public FluidFunnelDefinition {
        if (legacyId <= 0) throw new IllegalArgumentException("legacyId must be positive");
        if (Objects.requireNonNull(material, "material").isBlank()) {
            throw new IllegalArgumentException("material must not be blank");
        }
    }

    public static FluidFunnelDefinition forLegacyId(int legacyId) {
        FluidFunnelDefinition definition = ALL.get(legacyId);
        if (definition == null) throw new IllegalArgumentException("Not a fluid funnel: " + legacyId);
        return definition;
    }

    public static Map<Integer, FluidFunnelDefinition> allByLegacyId() {
        return ALL;
    }
}
