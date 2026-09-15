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

    /**
     * True when the catalog row carries enough forensic information to replay the
     * legacy concatenation into a concrete per-variant name (P12-H05 S2).
     *
     * <p>A concatenation row is replayable when it references no collapsed loop
     * variable ({@code VN[i]} / {@code +i+}) and every material reference can be
     * resolved ({@code aMat} needs a resolved {@code materialId}; bare
     * {@code MT.X.getLocal()} rows carry the resolved symbol in the same column).
     * The 15 collapsed metal-set rows (Chest/Safe/Locker families, where 61 legacy
     * material registrations collapse into one catalog row) and the 4 collapsed
     * tier-loop rows keep their family-template placeholder instead.</p>
     */
    public boolean hasReplayableLocalizedName() {
        if (hasStaticLocalizedName()) return true;
        if (localisedName.contains("VN[i]") || localisedName.contains("+i+")) return false;
        boolean referencesMaterial =
            localisedName.contains("aMat") || localisedName.contains(".getLocal()");
        if (!referencesMaterial) return true;
        if (!materialId.isEmpty()) return true;
        // A concrete material-symbol expression without a modern id is a legacy
        // any-alias (e.g. ANY.Quartz, pinned ANY.java L72/L131) whose display
        // name the localization layer knows; the collapsed metal-set rows carry
        // no expression at all and stay placeholder-named.
        return !materialExpression.isEmpty() && !materialExpression.endsWith("[i]");
    }

    @Override
    public int compareTo(MachineCatalogEntry other) {
        return id.compareTo(other.id());
    }
}
