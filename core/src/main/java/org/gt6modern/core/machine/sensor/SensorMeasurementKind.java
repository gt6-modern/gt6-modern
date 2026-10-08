// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Container-backed sensor source families ported from the pinned legacy
 * sensor tile entities (legacy commit 3703e403).
 *
 * <p>Each constant owns the exact legacy class name as it appears in the
 * machine catalog ({@code MachineCatalogEntry.legacyClass()}) and the unit
 * divisor applied to the <em>total</em> measured value/capacity after summing
 * all slots or tanks. The catalog stores the simple class name (for example
 * {@code MultiTileEntityItemometer}), not the fully-qualified source path, so
 * that simple name is what {@link #ofLegacyClass(String)} matches.</p>
 *
 * <p>The divisor is the whole point of the distinct families:</p>
 * <ul>
 *   <li>{@code MultiTileEntityItemometer}: raw item count, divisor 1;</li>
 *   <li>{@code MultiTileEntityStackometer}: nonempty stacks, divisor 1;</li>
 *   <li>{@code MultiTileEntityFluidometer}: total mB, divisor 1;</li>
 *   <li>{@code MultiTileEntityBucketometer}: total mB / 1000;</li>
 *   <li>{@code MultiTileEntityKiloBucketometer}: total mB / 1_000_000.</li>
 * </ul>
 *
 * <p>Only the five legacy class names below resolve. Unknown names (including
 * fully-qualified names, other sensor families and partial matches) must fail
 * the lookup: {@link #ofLegacyClass(String)} returns {@link Optional#empty()}
 * rather than falling back to any default, so an unsupported sensor is never
 * silently measured as an item or fluid source.</p>
 */
public enum SensorMeasurementKind {
    ITEMOMETER("MultiTileEntityItemometer", 1L),
    STACKOMETER("MultiTileEntityStackometer", 1L),
    FLUIDOMETER("MultiTileEntityFluidometer", 1L),
    BUCKETOMETER("MultiTileEntityBucketometer", 1000L),
    KILO_BUCKETOMETER("MultiTileEntityKiloBucketometer", 1_000_000L);

    private static final Map<String, SensorMeasurementKind> BY_LEGACY_CLASS = indexByLegacyClass();

    private final String legacyClass;
    private final long unitDivisor;

    SensorMeasurementKind(String legacyClass, long unitDivisor) {
        this.legacyClass = legacyClass;
        this.unitDivisor = unitDivisor;
    }

    /**
     * Exact legacy class name as stored by the machine catalog.
     *
     * <p>This is the simple class name (for example
     * {@code MultiTileEntityItemometer}), matching
     * {@code MachineCatalogEntry.legacyClass()} for the pinned catalog.</p>
     */
    public String legacyClass() {
        return legacyClass;
    }

    /** Raw-unit divisor applied to the summed total (1, 1000 or 1_000_000). */
    public long unitDivisor() {
        return unitDivisor;
    }

    /** True for the two item-container sources, false for the three fluid sources. */
    public boolean isItemFamily() {
        return this == ITEMOMETER || this == STACKOMETER;
    }

    /**
     * Safe lookup by exact legacy class name (as spelled in the catalog).
     * Returns empty for any name this phase does not support; never guesses a
     * default kind.
     */
    public static Optional<SensorMeasurementKind> ofLegacyClass(String legacyClass) {
        if (legacyClass == null) return Optional.empty();
        return Optional.ofNullable(BY_LEGACY_CLASS.get(legacyClass));
    }

    private static Map<String, SensorMeasurementKind> indexByLegacyClass() {
        Map<String, SensorMeasurementKind> map = new HashMap<>();
        for (SensorMeasurementKind kind : values()) {
            map.put(kind.legacyClass, kind);
        }
        return Collections.unmodifiableMap(map);
    }
}
