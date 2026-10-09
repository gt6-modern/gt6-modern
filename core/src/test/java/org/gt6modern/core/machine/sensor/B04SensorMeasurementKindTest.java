// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

/** Verifies the pinned legacy class-name mapping and safe Optional lookup. */
class B04SensorMeasurementKindTest {

    /** legacyId -> expected kind for the five container-backed catalog sensors. */
    private static final Map<Integer, SensorMeasurementKind> CATALOG_IDS = Map.of(
            31004, SensorMeasurementKind.ITEMOMETER,
            31005, SensorMeasurementKind.STACKOMETER,
            31006, SensorMeasurementKind.FLUIDOMETER,
            31007, SensorMeasurementKind.BUCKETOMETER,
            31022, SensorMeasurementKind.KILO_BUCKETOMETER);

    @Test
    void resolvesTheFiveExactLegacyClassNames() {
        assertEquals(SensorMeasurementKind.ITEMOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityItemometer").orElseThrow());
        assertEquals(SensorMeasurementKind.STACKOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityStackometer").orElseThrow());
        assertEquals(SensorMeasurementKind.FLUIDOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityFluidometer").orElseThrow());
        assertEquals(SensorMeasurementKind.BUCKETOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityBucketometer").orElseThrow());
        assertEquals(SensorMeasurementKind.KILO_BUCKETOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityKiloBucketometer").orElseThrow());
    }

    /**
     * Locks the mapping against the real catalog identity: the catalog stores
     * the SIMPLE legacy class name, and these five legacyIds are the
     * container-backed sensor families supported in this batch.
     */
    @Test
    void resolvesTheRealCatalogSensorEntries() {
        List<MachineCatalogEntry> sensors = MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);

        // This batch resolves exactly five of the catalog's SENSOR entries.
        // Do not assert a total count for the whole SENSOR family here.
        for (Map.Entry<Integer, SensorMeasurementKind> expected : CATALOG_IDS.entrySet()) {
            List<MachineCatalogEntry> matches = sensors.stream()
                    .filter(entry -> entry.legacyId() == expected.getKey())
                    .collect(Collectors.toList());
            assertEquals(1, matches.size(),
                    "expected a unique SENSOR catalog entry for legacyId " + expected.getKey());

            MachineCatalogEntry entry = matches.get(0);
            assertEquals(MachineFamily.SENSOR, entry.family(),
                    "legacyId " + expected.getKey() + " must be a SENSOR family entry");
            assertEquals(expected.getValue(),
                    SensorMeasurementKind.ofLegacyClass(entry.legacyClass()).orElseThrow(),
                    "legacyId " + expected.getKey() + " must map to " + expected.getValue());
        }
    }

    /** An unsupported real SENSOR class name must not resolve to a kind. */
    @Test
    void unsupportedRealSensorClassDoesNotResolve() {
        List<MachineCatalogEntry> sensors = MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);

        List<MachineCatalogEntry> geigerCounters = sensors.stream()
                .filter(entry -> entry.legacyId() == 31020)
                .collect(Collectors.toList());
        assertEquals(1, geigerCounters.size(),
                "expected a SENSOR catalog entry for legacyId 31020 (GeigerCounter)");

        MachineCatalogEntry geigerCounter = geigerCounters.get(0);
        assertEquals(MachineFamily.SENSOR, geigerCounter.family(),
                "legacyId 31020 must be a SENSOR family entry");
        assertTrue(SensorMeasurementKind.ofLegacyClass(geigerCounter.legacyClass()).isEmpty(),
                "unsupported SENSOR class " + geigerCounter.legacyClass()
                        + " must not resolve to a supported kind");
    }

    @Test
    void unknownNamesDoNotGuessADefaultKind() {
        assertTrue(SensorMeasurementKind.ofLegacyClass(null).isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityGibblometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityKiloGibblometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityItemometer ").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("Itemometer").isEmpty());
        // Fully-qualified names are not catalog identities in this phase.
        assertTrue(SensorMeasurementKind.ofLegacyClass(
                "gregtech.tileentity.sensors.MultiTileEntityItemometer").isEmpty());
    }

    @Test
    void unitDivisorsMatchLegacySemantics() {
        assertEquals(1L, SensorMeasurementKind.ITEMOMETER.unitDivisor());
        assertEquals(1L, SensorMeasurementKind.STACKOMETER.unitDivisor());
        assertEquals(1L, SensorMeasurementKind.FLUIDOMETER.unitDivisor());
        assertEquals(1_000L, SensorMeasurementKind.BUCKETOMETER.unitDivisor());
        assertEquals(1_000_000L, SensorMeasurementKind.KILO_BUCKETOMETER.unitDivisor());
    }

    @Test
    void familiesAreClassifiedConsistently() {
        assertTrue(SensorMeasurementKind.ITEMOMETER.isItemFamily());
        assertTrue(SensorMeasurementKind.STACKOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.FLUIDOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.BUCKETOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.KILO_BUCKETOMETER.isItemFamily());
    }

    @Test
    void legacyClassNameRoundTrips() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            Optional<SensorMeasurementKind> resolved = SensorMeasurementKind.ofLegacyClass(kind.legacyClass());
            assertEquals(Optional.of(kind), resolved);
        }
    }

    @Test
    void readingsArePlainLongCarriers() {
        SensorReading zero = SensorReading.ZERO;
        assertEquals(0L, zero.value());
        assertEquals(0L, zero.max());
        SensorReading reading = new SensorReading(Long.MAX_VALUE, 1_000_000L);
        assertEquals(Long.MAX_VALUE, reading.value());
        assertEquals(1_000_000L, reading.max());
        assertNotEquals(zero, reading);
    }
}
