// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Sensor source families ported from the pinned legacy sensor tile entities
 * (legacy commit 3703e403).
 *
 * <p>Each constant owns the exact legacy class name as it appears in the
 * machine catalog ({@code MachineCatalogEntry.legacyClass()}) and the unit
 * divisor applied to the <em>total</em> measured value/capacity after summing
 * all slots or tanks. The catalog stores the simple class name (for example
 * {@code MultiTileEntityItemometer}), not the fully-qualified source path, so
 * that simple name is what {@link #ofLegacyClass(String)} matches.</p>
 *
 * <p>Two families of source exist:</p>
 * <ul>
 *   <li>Container-backed families, which read a block-entity capability and
 *       own a {@link #unitDivisor()}:
 *       <ul>
 *         <li>{@code MultiTileEntityItemometer}: raw item count, divisor 1;</li>
 *         <li>{@code MultiTileEntityStackometer}: nonempty stacks, divisor 1;</li>
 *         <li>{@code MultiTileEntityFluidometer}: total mB, divisor 1;</li>
 *         <li>{@code MultiTileEntityBucketometer}: total mB / 1000;</li>
 *         <li>{@code MultiTileEntityKiloBucketometer}: total mB / 1_000_000.</li>
 *       </ul>
 *   </li>
 *   <li>World-backed families, which read the level or server and never a
 *       container capability:
 *       <ul>
 *         <li>{@code MultiTileEntityChronometer}: time of day in legacy
 *             "minutes", max 1440;</li>
 *         <li>{@code MultiTileEntityPlayerCounter}: connected player count / max;
 *         </li>
 *         <li>{@code MultiTileEntityTPSmeter}: legacy wall-clock TPS, max 2000.
 *         </li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p>Only the legacy class names below resolve. Unknown names (including
 * fully-qualified names, other sensor families such as the GeigerCounter and
 * partial matches) must fail the lookup: {@link #ofLegacyClass(String)} returns
 * {@link Optional#empty()} rather than falling back to any default, so an
 * unsupported sensor is never silently measured as an item or fluid source.</p>
 */
public enum SensorMeasurementKind {
    ITEMOMETER("MultiTileEntityItemometer", 1L),
    STACKOMETER("MultiTileEntityStackometer", 1L),
    FLUIDOMETER("MultiTileEntityFluidometer", 1L),
    BUCKETOMETER("MultiTileEntityBucketometer", 1000L),
    KILO_BUCKETOMETER("MultiTileEntityKiloBucketometer", 1_000_000L),
    CHRONOMETER("MultiTileEntityChronometer", 1L),
    PLAYER_COUNTER("MultiTileEntityPlayerCounter", 1L),
    TPS_METER("MultiTileEntityTPSmeter", 1L),
    LUMINOMETER("MultiTileEntityLuminometer", 1L),
    THERMOMETER("MultiTileEntityThermometer", 1L),
    ELECTROMETER("MultiTileEntityElectrometer", 1L),
    LASEROMETER("MultiTileEntityLaserometer", 1L),
    TACHOMETER("MultiTileEntityTachometer", 1L),
    WEIGHTOMETER_LIGHT("MultiTileEntityWeightometerLight", 1L),
    WEIGHTOMETER_MEDIUM("MultiTileEntityWeightometerMedium", 1L),
    WEIGHTOMETER_HEAVY("MultiTileEntityWeightometerHeavy", 1L),
    WEIGHTOMETER_SUPER_HEAVY("MultiTileEntityWeightometerSuperHeavy", 1L),
    GIBBLOMETER("MultiTileEntityGibblometer", 1000L),
    KILO_GIBBLOMETER("MultiTileEntityKiloGibblometer", 1_000_000L),
    PROGRESSMETER("MultiTileEntityProgressmeter", 1L);

    /** Fixed legacy chronometer max, from the pinned source. */
    public static final long CHRONOMETER_MAX = 1440L;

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

    /** Raw-unit divisor applied to the summed total (container and pressure families). */
    public long unitDivisor() {
        return unitDivisor;
    }

    /** True for the two item-container sources, false for every other family. */
    public boolean isItemFamily() {
        return this == ITEMOMETER || this == STACKOMETER;
    }

    /**
     * True only for the five families that read a block-entity container
     * capability ({@link #isItemFamily() items} or fluids). World-backed
     * families ({@link #CHRONOMETER}, {@link #PLAYER_COUNTER},
     * {@link #TPS_METER}) deliberately return false so that container sampling
     * can reject them instead of guessing an item or fluid source.
     */
    public boolean isContainerFamily() {
        return this == ITEMOMETER || this == STACKOMETER || this == FLUIDOMETER
            || this == BUCKETOMETER || this == KILO_BUCKETOMETER;
    }

    /**
     * True only for the transport-flow families: {@link #ELECTROMETER} (EU),
     * {@link #LASEROMETER} (LU), and {@link #TACHOMETER} (RU). These are
     * post-tick flows only and are never container-backed.
     */
    public boolean isTransportFlowFamily() {
        return this == ELECTROMETER || this == LASEROMETER || this == TACHOMETER;
    }

    /**
     * True only for the four weightometer families. These do not belong to
     * {@link #isContainerFamily()} or {@link #isTransportFlowFamily()}; their
     * dedicated conversion does not use {@link #unitDivisor()}.
     */
    public boolean isWeightFamily() {
        return this == WEIGHTOMETER_LIGHT || this == WEIGHTOMETER_MEDIUM
            || this == WEIGHTOMETER_HEAVY || this == WEIGHTOMETER_SUPER_HEAVY;
    }

    /**
     * True only for the two pressure families, {@link #GIBBLOMETER} and
     * {@link #KILO_GIBBLOMETER}, which read a block-entity {@code ITileEntityGibbl}
     * value. Independent of {@link #isContainerFamily()},
     * {@link #isTransportFlowFamily()} and {@link #isWeightFamily()}.
     */
    public boolean isPressureFamily() {
        return this == GIBBLOMETER || this == KILO_GIBBLOMETER;
    }

    /**
     * True only for {@link #PROGRESSMETER}, the two-provider adapter family
     * added in B04 phase 2. It reads either a mass-storage machine's whole-item
     * content or a redstone wire's legacy progress value; it is never
     * container-backed, transport-flow, weighted or pressure-backed, so every
     * other classifier returns false for it.
     */
    public boolean isProgressFamily() {
        return this == PROGRESSMETER;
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

    /**
     * Exact legacy chronometer conversion used by the world-backed runtime:
     * {@code (((dayTime + 6000) % 24000) * 60) / 1000}. The input is the
     * level's day time ({@code ServerLevel#getDayTime()}), NOT the game time
     * and NOT a wall clock. Both {@code %} and {@code /} are the source's exact
     * integer operations, so callers must not substitute {@code floorMod} or
     * any averaging. Fixed legacy max is {@link #CHRONOMETER_MAX}.
     */
    public static SensorReading chronometerReading(long dayTime) {
        long value = (((dayTime + 6000L) % 24000L) * 60L) / 1000L;
        return new SensorReading(value, CHRONOMETER_MAX);
    }

    /**
     * Legacy player counter: the server's actual connected player count against
     * the server's configured max, passed through verbatim. NOT a nearby-entity
     * or current-dimension count.
     */
    public static SensorReading playerCounterReading(int playerCount, int maxPlayers) {
        return new SensorReading(playerCount, maxPlayers);
    }

    /**
     * Legacy pressure reading for {@link #GIBBLOMETER} and
     * {@link #KILO_GIBBLOMETER}: the raw {@code ITileEntityGibbl} value and max
     * are each divided by this kind's {@link #unitDivisor()} using signed long
     * division, matching the legacy getters ({@code getCurrentValue()} /
     * {@code getCurrentMax()} divided by 1000 or 1000000). No unsigned
     * conversion, clamping, rounding or other adjustment is applied here;
     * callers perform the existing signed-int clamp afterwards via
     * {@code SensorState.tick(long, long)}.
     *
     * @throws IllegalArgumentException if this kind is not a
     *         {@link #isPressureFamily() pressure} family
     */
    public SensorReading pressureReading(long rawValue, long rawMax) {
        if (!isPressureFamily()) {
            throw new IllegalArgumentException("Not a pressure family: " + this);
        }
        return new SensorReading(rawValue / unitDivisor, rawMax / unitDivisor);
    }

    private static Map<String, SensorMeasurementKind> indexByLegacyClass() {
        Map<String, SensorMeasurementKind> map = new HashMap<>();
        for (SensorMeasurementKind kind : values()) {
            map.put(kind.legacyClass, kind);
        }
        return Collections.unmodifiableMap(map);
    }
}
