// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.recipe.MachineEnergyCatalogView;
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
) implements Comparable<MachineCatalogEntry>, MachineEnergyCatalogView.EnergyRow {
    public MachineCatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(legacyClass, "legacyClass");
        Objects.requireNonNull(localisedName, "localisedName");
    }

    @Override
    public int compareTo(MachineCatalogEntry other) {
        return id.compareTo(other.id());
    }

    /** The generated {@code resolution} string parsed into its typed disposition. */
    public MachineResolution typedResolution() {
        return MachineResolution.of(resolution);
    }

    /**
     * Whether this row is delivered as a modern machine block and item.
     *
     * <p>Two independent decisions must agree: the terminal resolution recorded by the
     * generator ({@link MachineResolution}, which is what "do not port" is expressed in
     * after #496) and the family's delivery semantics
     * ({@link MachineFamily#isModernRegistrationEligible()}). A row is registered only
     * when both say yes, so either signal alone can withhold a row.</p>
     */
    public boolean isModernRegistrationEligible() {
        return typedResolution().isModernRegistrationEligible()
            && family().isModernRegistrationEligible();
    }
}