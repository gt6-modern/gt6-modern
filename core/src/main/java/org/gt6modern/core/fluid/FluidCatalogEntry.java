// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Complete reviewed metadata for one GT6-owned fluid registration. */
public record FluidCatalogEntry(
    FluidDefinition definition,
    String enUs,
    String zhCn,
    int legacyState,
    long amountPerMaterialUnitMb,
    int density,
    int viscosity,
    int luminosity,
    List<String> legacyAliasLabels,
    String materialId,
    String provenance,
    String sourcePath,
    int sourceLine,
    int materialSourceLine,
    String legacyFullContainerExpression,
    String legacyEmptyContainerExpression,
    long legacyContainerAmountMb
) {
    public FluidCatalogEntry {
        Objects.requireNonNull(definition, "definition");
        requireText(enUs, "enUs");
        requireText(zhCn, "zhCn");
        if (legacyState < 0 || legacyState > 4) {
            throw new IllegalArgumentException("Legacy fluid state must be in [0, 4]");
        }
        if (amountPerMaterialUnitMb <= 0) {
            throw new IllegalArgumentException("Fluid amount per material unit must be positive");
        }
        if (viscosity <= 0) {
            throw new IllegalArgumentException("Fluid viscosity must be positive");
        }
        if (luminosity < 0 || luminosity > 15) {
            throw new IllegalArgumentException("Fluid luminosity must be in [0, 15]");
        }
        legacyAliasLabels = List.copyOf(Objects.requireNonNull(
            legacyAliasLabels, "legacyAliasLabels"
        ));
        materialId = Objects.requireNonNull(materialId, "materialId");
        requireText(provenance, "provenance");
        requireText(sourcePath, "sourcePath");
        if (sourceLine < 1 || materialSourceLine < 0) {
            throw new IllegalArgumentException("Fluid source lines are invalid");
        }
        legacyFullContainerExpression = Objects.requireNonNull(
            legacyFullContainerExpression, "legacyFullContainerExpression"
        );
        legacyEmptyContainerExpression = Objects.requireNonNull(
            legacyEmptyContainerExpression, "legacyEmptyContainerExpression"
        );
        if (legacyContainerAmountMb < 0) {
            throw new IllegalArgumentException("Legacy container amount cannot be negative");
        }
        boolean hasLegacyContainer = legacyContainerAmountMb > 0;
        if (hasLegacyContainer != !legacyFullContainerExpression.isBlank()
                || hasLegacyContainer != !legacyEmptyContainerExpression.isBlank()) {
            throw new IllegalArgumentException("Legacy fluid container fields are incomplete");
        }
    }

    public FluidId id() {
        return definition.id();
    }

    public FluidPhase phase() {
        return definition.phase();
    }

    public long temperatureKelvin() {
        return definition.temperatureKelvin();
    }

    public Set<String> legacyNames() {
        return definition.legacyNames();
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
