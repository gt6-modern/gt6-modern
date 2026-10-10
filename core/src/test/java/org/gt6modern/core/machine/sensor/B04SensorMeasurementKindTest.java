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

    /**
     * B04 phase 2: legacyId 31018 is the progressmeter and is the only
     * progress-family catalog sensor. The catalog stores its simple legacy
     * class name, never a fully-qualified path.
     */
    @Test
    void resolvesTheRealProgressmeterCatalogEntry() {
        List<MachineCatalogEntry> sensors = MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);

        List<MachineCatalogEntry> matches = sensors.stream()
                .filter(entry -> entry.legacyId() == 31018)
                .collect(Collectors.toList());
        assertEquals(1, matches.size(),
                "expected a unique SENSOR catalog entry for legacyId 31018");

        MachineCatalogEntry progressmeter = matches.get(0);
        assertEquals(MachineFamily.SENSOR, progressmeter.family(),
                "legacyId 31018 must be a SENSOR family entry");
        assertEquals(SensorMeasurementKind.PROGRESSMETER,
                SensorMeasurementKind.ofLegacyClass(progressmeter.legacyClass()).orElseThrow(),
                "legacyId 31018 must map to PROGRESSMETER");
    }

    /**
     * The full supported catalog surface is exactly nineteen legacyIds: the enum
     * exposes nineteen mapped constants, and each of those constants maps to one
     * actual catalog entry, while the two unsupported sensor entries
     * (GeigerCounter 31020 and Tachometer 31019) resolve to empty.
     */
    @Test
    void exactlyNineteenSupportedCatalogSensorEntries() {
        List<MachineCatalogEntry> sensors = MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);
        assertEquals(21, sensors.size(), "the SENSOR catalog must expose exactly 21 entries");

        Map<Integer, SensorMeasurementKind> expected = Map.ofEntries(
                Map.entry(31000, SensorMeasurementKind.THERMOMETER),
                Map.entry(31001, SensorMeasurementKind.GIBBLOMETER),
                Map.entry(31002, SensorMeasurementKind.LUMINOMETER),
                Map.entry(31003, SensorMeasurementKind.CHRONOMETER),
                Map.entry(31004, SensorMeasurementKind.ITEMOMETER),
                Map.entry(31005, SensorMeasurementKind.STACKOMETER),
                Map.entry(31006, SensorMeasurementKind.FLUIDOMETER),
                Map.entry(31007, SensorMeasurementKind.BUCKETOMETER),
                Map.entry(31010, SensorMeasurementKind.WEIGHTOMETER_LIGHT),
                Map.entry(31011, SensorMeasurementKind.WEIGHTOMETER_MEDIUM),
                Map.entry(31012, SensorMeasurementKind.WEIGHTOMETER_HEAVY),
                Map.entry(31013, SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY),
                Map.entry(31015, SensorMeasurementKind.ELECTROMETER),
                Map.entry(31016, SensorMeasurementKind.TPS_METER),
                Map.entry(31017, SensorMeasurementKind.PLAYER_COUNTER),
                Map.entry(31018, SensorMeasurementKind.PROGRESSMETER),
                Map.entry(31021, SensorMeasurementKind.LASEROMETER),
                Map.entry(31022, SensorMeasurementKind.KILO_BUCKETOMETER),
                Map.entry(31023, SensorMeasurementKind.KILO_GIBBLOMETER));

        Map<Integer, SensorMeasurementKind> actual = sensors.stream()
                .filter(entry -> SensorMeasurementKind.ofLegacyClass(entry.legacyClass()).isPresent())
                .collect(Collectors.toMap(MachineCatalogEntry::legacyId,
                        entry -> SensorMeasurementKind.ofLegacyClass(entry.legacyClass()).orElseThrow()));

        assertEquals(19, expected.size(), "the expected identity map must list exactly nineteen mappings");
        assertEquals(19, SensorMeasurementKind.values().length,
                "SensorMeasurementKind must expose exactly nineteen constants");
        assertEquals(19, actual.size(), "exactly nineteen catalog SENSOR entries must resolve to a mapped kind");
        assertEquals(expected, actual, "every supported SENSOR catalog legacyId must map to its exact kind");

        for (MachineCatalogEntry entry : sensors) {
            Optional<SensorMeasurementKind> resolved = SensorMeasurementKind.ofLegacyClass(entry.legacyClass());
            if (entry.legacyId() == 31019 || entry.legacyId() == 31020) {
                assertTrue(resolved.isEmpty(),
                        "unsupported sensor legacyId " + entry.legacyId() + " must resolve to empty");
            } else {
                assertEquals(expected.get(entry.legacyId()), resolved.orElseThrow(),
                        "supported sensor legacyId " + entry.legacyId() + " must resolve to its exact kind");
            }
        }

        assertTrue(!actual.containsKey(31019), "Tachometer 31019 must not resolve to a kind");
        assertTrue(!actual.containsKey(31020), "GeigerCounter 31020 must not resolve to a kind");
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
        assertEquals(1L, SensorMeasurementKind.PROGRESSMETER.unitDivisor(),
                "progressmeter uses no scaling divisor");
    }

    @Test
    void familiesAreClassifiedConsistently() {
        assertTrue(SensorMeasurementKind.ITEMOMETER.isItemFamily());
        assertTrue(SensorMeasurementKind.STACKOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.FLUIDOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.BUCKETOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.KILO_BUCKETOMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.PROGRESSMETER.isItemFamily());
    }

    /**
     * The progress classifier must be isolated: it is true only for
     * {@link SensorMeasurementKind#PROGRESSMETER} and every other family
     * classifier must be false for it. No family overlap is allowed.
     */
    @Test
    void progressFamilyIsIsolatedFromEveryOtherClassifier() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            boolean isProgress = kind == SensorMeasurementKind.PROGRESSMETER;
            assertEquals(isProgress, kind.isProgressFamily(),
                    kind + " isProgressFamily mismatch");
            if (isProgress) {
                assertFalse(kind.isItemFamily(), "progressmeter must not be an item family");
                assertFalse(kind.isContainerFamily(), "progressmeter must not be a container family");
                assertFalse(kind.isTransportFlowFamily(), "progressmeter must not be a transport-flow family");
                assertFalse(kind.isWeightFamily(), "progressmeter must not be a weight family");
                assertFalse(kind.isPressureFamily(), "progressmeter must not be a pressure family");
            } else {
                assertFalse(kind.isProgressFamily(),
                        kind + " must not be a progress family");
            }
        }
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
