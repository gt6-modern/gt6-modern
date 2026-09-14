// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** One deterministic machine definition row from the generated T127E machine catalog. */
public record MachineCatalogEntry(
    NamespacedId id,
    MachineFamily family,
    String legacyClass,
    int legacyId,
    int creativeTabId,
    String localisedName,
    String categoryName,
    String materialExpression,
    String materialId,
    String texture,
    String recipeMap,
    String recipeMapId,
    String energyAccepted,
    String energyEmitted,
    String energyAcceptedSides,
    long input,
    String output,
    long capacity,
    long efficiency,
    String invSideIn,
    String invSideOut,
    String invSideAutoIn,
    String invSideAutoOut,
    String tankSideIn,
    String tankSideOut,
    String tankSideAutoIn,
    String tankSideAutoOut,
    long tankCapacity,
    long parallel,
    String parallelDuration,
    boolean hidden,
    String hardness,
    String resistance,
    String fuelmap,
    String designs,
    String flammability,
    String outputSu,
    String resolution,
    String sourcePath,
    int sourceLine
) implements Comparable<MachineCatalogEntry> {
    public MachineCatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(legacyClass, "legacyClass");
        Objects.requireNonNull(localisedName, "localisedName");
    }

    /**
     * True when the catalog carries a literal legacy display name for this variant.
     * Concatenation expressions ({@code aMat.getLocal() + " ..."}) are material
     * parameterized and must not be surfaced as a literal name (P12-H05 S1).
     */
    public boolean hasStaticLocalizedName() {
        return localisedName.indexOf('+') < 0;
    }

    @Override
    public int compareTo(MachineCatalogEntry other) {
        return id.compareTo(other.id());
    }
}
