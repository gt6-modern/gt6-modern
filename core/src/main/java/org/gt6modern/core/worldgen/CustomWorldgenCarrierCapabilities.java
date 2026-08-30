// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.MaterialId;

/**
 * Explicit pure-core declaration that a material has a placeable carrier for
 * a custom worldgen family.
 *
 * <p>Material registration or {@code ORE_FORMS} alone is not sufficient:
 * small ore and bedrock ore use different host-aware blocks from large veins.
 * One declaration attests that every carrier used by that family and the
 * configured placement scope exists; for BEDROCK that includes its normal and
 * small-ore placement lanes. A future platform adapter must derive this value
 * from the carriers it has actually registered. Until then the ordinary
 * parser overloads use {@link #none()} and therefore reject every non-empty
 * material-bearing row.</p>
 */
public record CustomWorldgenCarrierCapabilities(
    Set<MaterialId> bedrockOreMaterials,
    Set<MaterialId> smallOreMaterials,
    Set<MaterialId> largeVeinMaterials
) {
    public CustomWorldgenCarrierCapabilities {
        bedrockOreMaterials = immutableIds(bedrockOreMaterials, "bedrockOreMaterials");
        smallOreMaterials = immutableIds(smallOreMaterials, "smallOreMaterials");
        largeVeinMaterials = immutableIds(largeVeinMaterials, "largeVeinMaterials");
    }

    public static CustomWorldgenCarrierCapabilities none() {
        return new CustomWorldgenCarrierCapabilities(Set.of(), Set.of(), Set.of());
    }

    public boolean supports(CustomWorldgenSlotFamily family, MaterialId material) {
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(material, "material");
        return switch (family) {
            case BEDROCK -> bedrockOreMaterials.contains(material);
            case SMALL_ORE -> smallOreMaterials.contains(material);
            case LARGE_VEIN -> largeVeinMaterials.contains(material);
        };
    }

    private static Set<MaterialId> immutableIds(Collection<MaterialId> values, String name) {
        Objects.requireNonNull(values, name);
        TreeSet<MaterialId> ids = new TreeSet<>();
        for (MaterialId value : values) {
            if (value == null) {
                throw new IllegalArgumentException(name + " must not contain null");
            }
            ids.add(value);
        }
        return Collections.unmodifiableSet(ids);
    }
}
