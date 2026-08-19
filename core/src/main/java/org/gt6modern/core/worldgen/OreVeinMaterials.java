// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.MaterialId;

/** Material roles used by the four legacy large-vein placement passes. */
public record OreVeinMaterials(
    Optional<MaterialId> top,
    Optional<MaterialId> bottom,
    Optional<MaterialId> between,
    Optional<MaterialId> spread
) {
    public OreVeinMaterials {
        Objects.requireNonNull(top, "top");
        Objects.requireNonNull(bottom, "bottom");
        Objects.requireNonNull(between, "between");
        Objects.requireNonNull(spread, "spread");
        if (top.isEmpty() && bottom.isEmpty() && between.isEmpty() && spread.isEmpty()) {
            throw new IllegalArgumentException("An ore vein requires at least one material role");
        }
    }

    public static OreVeinMaterials of(
        MaterialId top,
        MaterialId bottom,
        MaterialId between,
        MaterialId spread
    ) {
        return new OreVeinMaterials(
            Optional.of(Objects.requireNonNull(top, "top")),
            Optional.of(Objects.requireNonNull(bottom, "bottom")),
            Optional.of(Objects.requireNonNull(between, "between")),
            Optional.of(Objects.requireNonNull(spread, "spread"))
        );
    }

    /** Distinct referenced materials in stable identity order. */
    public Set<MaterialId> distinctMaterials() {
        TreeSet<MaterialId> materials = new TreeSet<>();
        top.ifPresent(materials::add);
        bottom.ifPresent(materials::add);
        between.ifPresent(materials::add);
        spread.ifPresent(materials::add);
        return Collections.unmodifiableSet(materials);
    }
}
