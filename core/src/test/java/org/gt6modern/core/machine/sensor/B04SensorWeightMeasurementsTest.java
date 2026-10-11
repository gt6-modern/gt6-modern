// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class B04SensorWeightMeasurementsTest {

    private static final long MAX_VALUE = 65535L;

    @Test
    void weightKindLegacyClassMappingsAreExact() {
        assertSame(SensorMeasurementKind.WEIGHTOMETER_LIGHT,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometerLight").orElseThrow());
        assertSame(SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometerMedium").orElseThrow());
        assertSame(SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometerHeavy").orElseThrow());
        assertSame(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometerSuperHeavy").orElseThrow());
    }

    @Test
    void weightKindLegacyClassAndDivisorPins() {
        assertEquals("MultiTileEntityWeightometerLight",
                SensorMeasurementKind.WEIGHTOMETER_LIGHT.legacyClass());
        assertEquals("MultiTileEntityWeightometerMedium",
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM.legacyClass());
        assertEquals("MultiTileEntityWeightometerHeavy",
                SensorMeasurementKind.WEIGHTOMETER_HEAVY.legacyClass());
        assertEquals("MultiTileEntityWeightometerSuperHeavy",
                SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY.legacyClass());

        assertEquals(1L, SensorMeasurementKind.WEIGHTOMETER_LIGHT.unitDivisor());
        assertEquals(1L, SensorMeasurementKind.WEIGHTOMETER_MEDIUM.unitDivisor());
        assertEquals(1L, SensorMeasurementKind.WEIGHTOMETER_HEAVY.unitDivisor());
        assertEquals(1L, SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY.unitDivisor());
    }

    @Test
    void weightFamilyIsolatedToFourKinds() {
        assertTrue(SensorMeasurementKind.WEIGHTOMETER_LIGHT.isWeightFamily());
        assertTrue(SensorMeasurementKind.WEIGHTOMETER_MEDIUM.isWeightFamily());
        assertTrue(SensorMeasurementKind.WEIGHTOMETER_HEAVY.isWeightFamily());
        assertTrue(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY.isWeightFamily());

        assertFalse(SensorMeasurementKind.ITEMOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.STACKOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.FLUIDOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.BUCKETOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.KILO_BUCKETOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.CHRONOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.PLAYER_COUNTER.isWeightFamily());
        assertFalse(SensorMeasurementKind.TPS_METER.isWeightFamily());
        assertFalse(SensorMeasurementKind.LUMINOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.THERMOMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.ELECTROMETER.isWeightFamily());
        assertFalse(SensorMeasurementKind.LASEROMETER.isWeightFamily());
    }

    @Test
    void existingFamiliesUnchanged() {
        SensorMeasurementKind[] existingNonWeigh = {
            SensorMeasurementKind.CHRONOMETER,
            SensorMeasurementKind.TPS_METER,
            SensorMeasurementKind.ITEMOMETER,
            SensorMeasurementKind.STACKOMETER,
            SensorMeasurementKind.FLUIDOMETER,
            SensorMeasurementKind.BUCKETOMETER,
            SensorMeasurementKind.KILO_BUCKETOMETER,
            SensorMeasurementKind.ELECTROMETER,
            SensorMeasurementKind.LASEROMETER
        };

        assertTrue(SensorMeasurementKind.ITEMOMETER.isItemFamily());
        assertTrue(SensorMeasurementKind.STACKOMETER.isItemFamily());
        for (SensorMeasurementKind kind : existingNonWeigh) {
            if (kind != SensorMeasurementKind.ITEMOMETER && kind != SensorMeasurementKind.STACKOMETER) {
                assertFalse(kind.isItemFamily(), kind.name());
            }
        }

        assertTrue(SensorMeasurementKind.ITEMOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.STACKOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.FLUIDOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.BUCKETOMETER.isContainerFamily());
        assertTrue(SensorMeasurementKind.KILO_BUCKETOMETER.isContainerFamily());
        for (SensorMeasurementKind kind : existingNonWeigh) {
            if (kind != SensorMeasurementKind.ITEMOMETER
                && kind != SensorMeasurementKind.STACKOMETER
                && kind != SensorMeasurementKind.FLUIDOMETER
                && kind != SensorMeasurementKind.BUCKETOMETER
                && kind != SensorMeasurementKind.KILO_BUCKETOMETER) {
                assertFalse(kind.isContainerFamily(), kind.name());
            }
        }

        assertTrue(SensorMeasurementKind.ELECTROMETER.isTransportFlowFamily());
        assertTrue(SensorMeasurementKind.LASEROMETER.isTransportFlowFamily());
        for (SensorMeasurementKind kind : existingNonWeigh) {
            if (kind != SensorMeasurementKind.ELECTROMETER
                && kind != SensorMeasurementKind.LASEROMETER) {
                assertFalse(kind.isTransportFlowFamily(), kind.name());
            }
        }

        assertFalse(SensorMeasurementKind.CHRONOMETER.isTransportFlowFamily());
        assertFalse(SensorMeasurementKind.TPS_METER.isTransportFlowFamily());

        SensorMeasurementKind[] weigh = {
            SensorMeasurementKind.WEIGHTOMETER_LIGHT,
            SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
            SensorMeasurementKind.WEIGHTOMETER_HEAVY,
            SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY
        };
        for (SensorMeasurementKind kind : weigh) {
            assertFalse(kind.isItemFamily(), kind.name());
            assertFalse(kind.isContainerFamily(), kind.name());
            assertFalse(kind.isTransportFlowFamily(), kind.name());
        }
    }

    @Test
    void ofLegacyClassRejectsNullOrUnknownOrFqcn() {
        assertEquals(Optional.empty(), SensorMeasurementKind.ofLegacyClass(null));
        assertEquals(Optional.empty(), SensorMeasurementKind.ofLegacyClass(""));
        assertEquals(Optional.empty(), SensorMeasurementKind.ofLegacyClass("NoSuchMeter"));
        assertEquals(Optional.empty(),
                SensorMeasurementKind.ofLegacyClass("org.gt6modern.core.machine.sensor.SensorMeasurementKind"));
        assertEquals(Optional.empty(),
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometerLightExtra"));
    }

    @Test
    void readingZeroAndMaxForAllWeightKinds() {
        assertReading(0L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 0.0));
        assertReading(0L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 0.0));
        assertReading(0L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY, 0.0));
        assertReading(0L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 0.0));

        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 65.535));
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 65535.0));
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY, 65535000.0));
        assertReading(65535L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 65535000000.0));
    }

    @Test
    void readingImmediatelyBelowThresholdUsesLiteral() {
        assertReading(65534L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, Math.nextDown(65535.0)));
        assertReading(65534L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, Math.nextDown(65.535)));
        assertReading(65534L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                        Math.nextDown(65535000.0)));
        assertReading(65534L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY,
                        Math.nextDown(65535000000.0)));
    }

    @Test
    void readingAboveThresholdSaturates() {
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 66.0));
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 70000.0));
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY, 70000000.0));
        assertReading(65535L,
                SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 70000000000.0));
    }

    @Test
    void readingNormalUnitConversion() {
        assertReading(1000L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 1.0));
        assertReading(100L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 0.1));
        assertReading(1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 1.0));
        assertReading(65535L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 65535.0));
        assertReading(1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY, 1000.0));
        assertReading(1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 1000000.0));
    }

    @Test
    void readingNoLowerClampTruncatesTowardZero() {
        assertReading(-1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, -1.9));
        assertReading(0L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, -0.0006));
        assertReading(-1900L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_LIGHT, -1.9));
        assertReading(-1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_HEAVY, -1900.0));
        assertReading(-1L, SensorWeightMeasurements.reading(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, -1900000.0));
    }

    @Test
    void readingNonWeightKindRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.reading(SensorMeasurementKind.ITEMOMETER, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.reading(SensorMeasurementKind.CHRONOMETER, 0.0));
    }

    @Test
    void measureEmptyCallbackNeverReadAndMaxIsPinned() {
        SensorMeasurementKind[] kinds = {
                SensorMeasurementKind.WEIGHTOMETER_LIGHT,
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
                SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY
        };
        double[] kgThresholds = {65.535, 65535.0, 65535000.0, 65535000000.0};

        for (int i = 0; i < kinds.length; i++) {
            SensorMeasurementKind kind = kinds[i];
            double kgThreshold = kgThresholds[i];
            AtomicInteger slotReads = new AtomicInteger(0);
            SensorReading reading = SensorWeightMeasurements.measure(kind, 0, slotIndex -> {
                slotReads.incrementAndGet();
                fail("callback must never be invoked for empty inventory");
                return 0.0;
            });
            assertReading(0L, reading);
            assertEquals(0, slotReads.get(), "callback must never read a slot for kind " + kind);
        }
    }

    @Test
    void measureAccumulatesFractionalThenCasts() {
        assertReading(1L, SensorWeightMeasurements.measure(
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 2, i -> 0.6));
        assertReading(1L, SensorWeightMeasurements.measure(
                SensorMeasurementKind.WEIGHTOMETER_LIGHT, 2, i -> 0.0006));
        assertReading(1L, SensorWeightMeasurements.measure(
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 3, i -> 0.6));
        assertReading(1L, SensorWeightMeasurements.measure(
                SensorMeasurementKind.WEIGHTOMETER_HEAVY, 2, i -> 600.0));
        assertReading(1L, SensorWeightMeasurements.measure(
                SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 2, i -> 600000.0));
    }

    @Test
    void measureBelowThresholdUsesLiteral() {
        assertReading(65534L, SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, 1,
                i -> Math.nextDown(65535.0)));
        assertReading(65534L, SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_LIGHT, 1,
                i -> Math.nextDown(65.535)));
        assertReading(65534L, SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_HEAVY, 1,
                i -> Math.nextDown(65535000.0)));
        assertReading(65534L, SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY, 1,
                i -> Math.nextDown(65535000000.0)));
    }

    @Test
    void measureExactThresholdStopsWithoutReadingSubsequentSlots() {
        SensorMeasurementKind[] kinds = {
            SensorMeasurementKind.WEIGHTOMETER_LIGHT,
            SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
            SensorMeasurementKind.WEIGHTOMETER_HEAVY,
            SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY
        };
        double[] thresholds = {65.535, 65535.0, 65535000.0, 65535000000.0};

        for (int k = 0; k < kinds.length; k++) {
            SensorMeasurementKind kind = kinds[k];
            double thresholdKg = thresholds[k];
            AtomicInteger reads = new AtomicInteger();

            SensorReading reading = SensorWeightMeasurements.measure(kind, 3, index -> {
                int previousReads = reads.getAndIncrement();
                assertEquals(index, previousReads);
                if (index >= 2) {
                    fail("must not read slot " + index);
                }
                return thresholdKg / 2.0;
            });

            assertEquals(2, reads.get());
            assertReading(65535L, reading);
        }
    }

    @Test
    void measureOvershootEarlyStopDoesNotTouchSubsequentCallback() {
        final SensorMeasurementKind[] kinds = new SensorMeasurementKind[] {
                SensorMeasurementKind.WEIGHTOMETER_LIGHT,
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
                SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY
        };
        for (final SensorMeasurementKind kind : kinds) {
            final double threshold;
            switch (kind) {
                case WEIGHTOMETER_LIGHT:
                    threshold = 65.535;
                    break;
                case WEIGHTOMETER_MEDIUM:
                    threshold = 65535.0;
                    break;
                case WEIGHTOMETER_HEAVY:
                    threshold = 65535000.0;
                    break;
                case WEIGHTOMETER_SUPER_HEAVY:
                    threshold = 65535000000.0;
                    break;
                default:
                    throw new AssertionError("Unexpected kind: " + kind);
            }
            final AtomicInteger reads = new AtomicInteger();
            final SensorReading reading = SensorWeightMeasurements.measure(kind, 3, slot -> {
                final int previousReads = reads.getAndIncrement();
                assertEquals(slot, previousReads);
                if (slot == 0) {
                    return threshold / 2;
                }
                if (slot == 1) {
                    return threshold;
                }
                return fail("must not read third slot");
            });
            assertEquals(2, reads.get());
            assertReading(65535L, reading);
        }
    }

    @Test
    void measureNonWeightRejectedBeforeCallback() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.measure(SensorMeasurementKind.STACKOMETER, 1,
                        i -> fail("slotWeightKg must not be called for non-weight kind")));
    }

    private static void assertReading(long expectedValue, SensorReading reading) {
        assertEquals(expectedValue, reading.value(), "value");
        assertEquals(MAX_VALUE, reading.max(), "max");
    }
}
