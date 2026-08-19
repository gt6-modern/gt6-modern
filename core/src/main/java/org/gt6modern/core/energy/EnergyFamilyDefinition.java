// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;

/** Data-driven semantics for one native GT6 energy family. */
public record EnergyFamilyDefinition(
    EnergyTypeId id,
    String legacySymbol,
    EnergySizeMeaning sizeMeaning,
    EnergyAmountMeaning amountMeaning,
    boolean negativeSizeAllowed,
    boolean sizeIrrelevant,
    boolean alternating,
    boolean exploding,
    boolean kinetic,
    int sourceLine
) implements Comparable<EnergyFamilyDefinition> {
    public EnergyFamilyDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(legacySymbol, "legacySymbol");
        Objects.requireNonNull(sizeMeaning, "sizeMeaning");
        Objects.requireNonNull(amountMeaning, "amountMeaning");
        if (legacySymbol.isBlank() || sourceLine <= 0) {
            throw new IllegalArgumentException("Incomplete energy family definition");
        }
        if (sizeIrrelevant != (sizeMeaning == EnergySizeMeaning.IRRELEVANT)) {
            throw new IllegalArgumentException("Size policy disagrees with size meaning: " + id);
        }
    }

    @Override
    public int compareTo(EnergyFamilyDefinition other) {
        return id.compareTo(other.id);
    }
}
