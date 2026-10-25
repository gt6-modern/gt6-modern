// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * B04 phase 1 exact lookup, classification and isolation checks for the three
 * transport-flow sensor kinds pinned to legacy 3703e403.
 */
class B04TransportSensorKindTest {

    @Test
    void electrometerResolvesExactLegacyClass() {
        Optional<SensorMeasurementKind> kind =
            SensorMeasurementKind.ofLegacyClass("MultiTileEntityElectrometer");
        assertTrue(kind.isPresent());
        assertSame(SensorMeasurementKind.ELECTROMETER, kind.get());
        assertEquals(1L, kind.get().unitDivisor());
    }

    @Test
    void laserometerResolvesExactLegacyClass() {
        Optional<SensorMeasurementKind> kind =
            SensorMeasurementKind.ofLegacyClass("MultiTileEntityLaserometer");
        assertTrue(kind.isPresent());
        assertSame(SensorMeasurementKind.LASEROMETER, kind.get());
        assertEquals(1L, kind.get().unitDivisor());
    }

    @Test
    void tachometerResolvesOnlyItsExactClassAndTransportFamily() {
        var kind = SensorMeasurementKind.ofLegacyClass("MultiTileEntityTachometer").orElseThrow();
        assertSame(SensorMeasurementKind.TACHOMETER, kind);
        assertEquals(1L, kind.unitDivisor());
        assertTrue(kind.isTransportFlowFamily());
        assertFalse(kind.isItemFamily());
        assertFalse(kind.isContainerFamily());
        assertFalse(kind.isWeightFamily());
        assertFalse(kind.isPressureFamily());
        assertFalse(kind.isProgressFamily());
        assertTrue(SensorMeasurementKind.ofLegacyClass("gregtech.tileentity.sensors.MultiTileEntityTachometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityTachometerX").isEmpty());
    }

    @Test
    void flowKindsAreNotContainerFamily() {
        assertFalse(SensorMeasurementKind.ELECTROMETER.isContainerFamily());
        assertFalse(SensorMeasurementKind.LASEROMETER.isContainerFamily());
        assertFalse(SensorMeasurementKind.ELECTROMETER.isItemFamily());
        assertFalse(SensorMeasurementKind.LASEROMETER.isItemFamily());
    }

    @Test
    void flowKindsAreTransportFlowFamily() {
        assertTrue(SensorMeasurementKind.ELECTROMETER.isTransportFlowFamily());
        assertTrue(SensorMeasurementKind.LASEROMETER.isTransportFlowFamily());
    }

    @Test
    void preexistingKindsAreNotTransportFlowFamily() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind == SensorMeasurementKind.ELECTROMETER
                || kind == SensorMeasurementKind.LASEROMETER
                || kind == SensorMeasurementKind.TACHOMETER) {
                continue;
            }
            assertFalse(kind.isTransportFlowFamily(), kind.name());
        }
    }

    @Test
    void unknownAndFullyQualifiedNamesRemainUnsupported() {
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityGeigerCounter").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityUnknown").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass(
            "org.gt6modern.core.machine.sensor.MultiTileEntityElectrometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass(
            "org.gt6modern.core.machine.sensor.MultiTileEntityLaserometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityElectrometerX").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("xMultiTileEntityElectrometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass(null).isEmpty());
    }
}
