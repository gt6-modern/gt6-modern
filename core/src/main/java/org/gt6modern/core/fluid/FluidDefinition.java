// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.RgbaColor;

/** Immutable gameplay metadata for one stable semantic fluid identity. */
public record FluidDefinition(
    FluidId id,
    FluidPhase phase,
    long temperatureKelvin,
    RgbaColor color,
    Set<FluidTag> tags,
    Set<String> legacyNames
) {
    public FluidDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(color, "color");
        tags = Set.copyOf(Objects.requireNonNull(tags, "tags"));
        legacyNames = Set.copyOf(Objects.requireNonNull(legacyNames, "legacyNames"));
        if (temperatureKelvin <= 0) {
            throw new IllegalArgumentException("Fluid temperature must be positive");
        }
        if (legacyNames.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Fluid tags and legacy names must be non-blank");
        }
    }

    public boolean hasTag(FluidTag tag) {
        return tags.contains(Objects.requireNonNull(tag, "tag"));
    }
}
