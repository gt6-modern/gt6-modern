// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.TpsMeasurementWindow;
import org.junit.jupiter.api.Test;

/**
 * Pure tests for the world-backed B04 sensor calculations and kind mapping.
 * These use no Minecraft types and no real clock. The chronometer and player
 * counter math lives on {@link SensorMeasurementKind} (the production call
 * path), so those factories are exercised directly.
 */
class B04WorldSensorRuntimeTest {

    // ------------------------------------------------------------------
    // Kind mapping
    // ------------------------------------------------------------------

    @Test
    void resolvesAllEightSupportedLegacyClasses() {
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
        assertEquals(SensorMeasurementKind.CHRONOMETER,
            SensorMeasurementKind.ofLegacyClass("MultiTileEntityChronometer").orElseThrow());
        assertEquals(SensorMeasurementKind.PLAYER_COUNTER,
            SensorMeasurementKind.ofLegacyClass("MultiTileEntityPlayerCounter").orElseThrow());
        assertEquals(SensorMeasurementKind.TPS_METER,
            SensorMeasurementKind.ofLegacyClass("MultiTileEntityTPSmeter").orElseThrow());
    }

    @Test
    void unknownAndNonContainerLookupsStayUnsupported() {
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityGeigerCounter").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("gregtech.tileentity.sensors.MultiTileEntityChronometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityChronomete").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass(null).isEmpty());
    }

    @Test
    void containerFamilyPredicateIsExact() {
        assertTrue(SensorMeasurementKind.ITEMOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.STACKOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.FLUIDOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.BUCKETOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.KILO_BUCKETOMETER.isContainerFamily());
        assertFalse(SensorMeasurementKind.CHRONOMETER.isContainerFamily());
        assertFalse(SensorMeasurementKind.PLAYER_COUNTER.isContainerFamily());
        assertFalse(SensorMeasurementKind.TPS_METER.isContainerFamily());
    }

    @Test
    void containerSamplerRejectsNonContainerKinds() {
        assertThrows(IllegalArgumentException.class,
            () -> SensorContainerMeasurements.measure(SensorMeasurementKind.CHRONOMETER, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> SensorContainerMeasurements.measure(SensorMeasurementKind.PLAYER_COUNTER, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> SensorContainerMeasurements.measure(SensorMeasurementKind.TPS_METER, null, null));
    }

    // ------------------------------------------------------------------
    // Chronometer
    // ------------------------------------------------------------------

    @Test
    void chronometerMatchesLegacyFormulaAtBoundaries() {
        assertEquals(360L, SensorMeasurementKind.chronometerReading(0L).value());
        assertEquals(360L, SensorMeasurementKind.chronometerReading(24000L).value());
        assertEquals(720L, SensorMeasurementKind.chronometerReading(6000L).value());
        assertEquals(1439L, SensorMeasurementKind.chronometerReading(17999L).value());
        assertEquals(0L, SensorMeasurementKind.chronometerReading(18000L).value());
        assertEquals(359L, SensorMeasurementKind.chronometerReading(23999L).value());
    }

    @Test
    void chronometerMaxIs1440() {
        assertEquals(1440L, SensorMeasurementKind.chronometerReading(0L).max());
        assertEquals(1440L, SensorMeasurementKind.CHRONOMETER_MAX);
    }

    // ------------------------------------------------------------------
    // Player counter
    // ------------------------------------------------------------------

    @Test
    void playerCounterReportsCountAndMaxVerbatim() {
        SensorReading reading = SensorMeasurementKind.playerCounterReading(7, 42);
        assertEquals(new SensorReading(7L, 42L), reading);
    }

    // ------------------------------------------------------------------
    // TPS window contract used by the runtime
    // ------------------------------------------------------------------

    @Test
    void tpsWindowReadsMax2000() {
        assertEquals(2000L, new TpsMeasurementWindow(0L).reading().max());
        assertEquals(TpsMeasurementWindow.MAX, new TpsMeasurementWindow(0L).reading().max());
    }
}
