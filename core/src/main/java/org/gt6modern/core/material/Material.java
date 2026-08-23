// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/** Immutable, language-neutral material semantics for the pure Java core. */
public record Material(
    MaterialId id,
    MaterialKind kind,
    Optional<ElementStats> elementStats,
    ThermalProperties thermalProperties,
    RgbaColor solidColor,
    Set<MaterialTag> tags,
    List<MaterialComponent> components
) {
    public Material {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(elementStats, "elementStats");
        Objects.requireNonNull(thermalProperties, "thermalProperties");
        Objects.requireNonNull(solidColor, "solidColor");
        tags = Collections.unmodifiableSet(new TreeSet<>(Objects.requireNonNull(tags, "tags")));
        components = List.copyOf(Objects.requireNonNull(components, "components"));

        if (kind == MaterialKind.ELEMENT) {
            if (elementStats.isEmpty() || !components.isEmpty()) {
                throw new IllegalArgumentException(
                    "Element materials require element stats and no alloy components"
                );
            }
        } else if (kind == MaterialKind.SIMPLE) {
            if (elementStats.isPresent() || !components.isEmpty()) {
                throw new IllegalArgumentException(
                    "Simple materials carry no element stats and no components"
                );
            }
        } else if (elementStats.isPresent() || components.isEmpty()) {
            throw new IllegalArgumentException(
                "Alloy materials require components and no element stats"
            );
        }

        Set<MaterialId> componentIds = new HashSet<>();
        for (MaterialComponent component : components) {
            if (component.materialId().equals(id)) {
                throw new IllegalArgumentException("Material cannot contain itself: " + id);
            }
            if (!componentIds.add(component.materialId())) {
                throw new IllegalArgumentException(
                    "Duplicate material component: " + component.materialId()
                );
            }
        }
    }

    public static Material element(
        MaterialId id,
        ElementStats elementStats,
        ThermalProperties thermalProperties,
        RgbaColor solidColor,
        Set<MaterialTag> tags
    ) {
        return new Material(
            id,
            MaterialKind.ELEMENT,
            Optional.of(elementStats),
            thermalProperties,
            solidColor,
            tags,
            List.of()
        );
    }

    public static Material alloy(
        MaterialId id,
        ThermalProperties thermalProperties,
        RgbaColor solidColor,
        Set<MaterialTag> tags,
        List<MaterialComponent> components
    ) {
        return new Material(
            id,
            MaterialKind.ALLOY,
            Optional.empty(),
            thermalProperties,
            solidColor,
            tags,
            components
        );
    }

    public static Material simple(
        MaterialId id,
        ThermalProperties thermalProperties,
        RgbaColor solidColor,
        Set<MaterialTag> tags
    ) {
        return new Material(
            id,
            MaterialKind.SIMPLE,
            Optional.empty(),
            thermalProperties,
            solidColor,
            tags,
            List.of()
        );
    }

    public boolean hasTag(MaterialTag tag) {
        return tags.contains(Objects.requireNonNull(tag, "tag"));
    }
}
