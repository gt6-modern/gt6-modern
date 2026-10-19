// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.Test;

/**
 * B04 pressure-family tests: verifies the two Gibblometer sensor kinds, their
 * exact legacy class names and real catalog IDs (31001/31023), the signed
 * division semantics of {@link SensorMeasurementKind#pressureReading(long, long)},
 * the independence of the pressure kinds from the other sensor families, and
 * that the long raw values are only clamped inside
 * {@link SensorState#tick(long, long)} (never before).
 *
 * <p>Also locks the real fluid-pipe catalog envelope (channel/resolution
 * behaviour) that the pressure sampling path is built on.</p>
 */
class B04SensorPressureKindTest {

    /** The seven fluid-pipe variants, in canonical smallest-to-largest order. */
    private static final List<String> FLUID_PIPE_VARIANTS = List.of(
            "tiny", "small", "medium", "large", "huge", "quadruple", "nonuple");

    /** Real raw catalog maximum that yields the headline Gibbl/KiloGibbl figures. */
    private static final long RAW_CATALOG_MAX = 24_000_000_000L;

    // ------------------------------------------------------------------
    // Exact legacy class names
    // ------------------------------------------------------------------

    @Test
    void resolvesTheTwoExactLegacyPressureClassNames() {
        assertEquals(SensorMeasurementKind.GIBBLOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityGibblometer").orElseThrow());
        assertEquals(SensorMeasurementKind.KILO_GIBBLOMETER,
                SensorMeasurementKind.ofLegacyClass("MultiTileEntityKiloGibblometer").orElseThrow());
        assertEquals("MultiTileEntityGibblometer", SensorMeasurementKind.GIBBLOMETER.legacyClass());
        assertEquals("MultiTileEntityKiloGibblometer", SensorMeasurementKind.KILO_GIBBLOMETER.legacyClass());
    }

    @Test
    void legacyClassNameRoundTripsForPressureKinds() {
        for (SensorMeasurementKind kind : EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER)) {
            assertEquals(Optional.of(kind),
                    SensorMeasurementKind.ofLegacyClass(kind.legacyClass()));
        }
    }

    /** Names that are NOT the two pressure kinds must not resolve. */
    @Test
    void partialAndUnsupportedNamesDoNotResolveToPressureKinds() {
        assertTrue(SensorMeasurementKind.ofLegacyClass("Gibblometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityGibblometer ").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass(
                "gregtech.tileentity.sensors.MultiTileEntityGibblometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityWeightometer").isEmpty());
        assertTrue(SensorMeasurementKind.ofLegacyClass("MultiTileEntityGeigerCounter").isEmpty());
    }

    // ------------------------------------------------------------------
    // Real catalog IDs 31001 / 31023
    // ------------------------------------------------------------------

    /**
     * The two pressure kinds must be uniquely identifiable in the real SENSOR
     * catalog by their exact legacy class name. IDs are asserted only when the
     * catalog actually assigns them; the lookup itself is by exact class name.
     */
    @Test
    void pressureKindsResolveToRealCatalogEntries() {
        List<MachineCatalogEntry> sensors =
                MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);

        assertUniqueSensorByClass(sensors, "MultiTileEntityGibblometer",
                SensorMeasurementKind.GIBBLOMETER);
        assertUniqueSensorByClass(sensors, "MultiTileEntityKiloGibblometer",
                SensorMeasurementKind.KILO_GIBBLOMETER);
    }

    /** Locks the real catalog IDs 31001 and 31023 to the two pressure classes. */
    @Test
    void pressureKindsMatchTheirRealCatalogIds() {
        List<MachineCatalogEntry> sensors =
                MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR);

        assertUniqueSensorById(sensors, 31001, "MultiTileEntityGibblometer");
        assertUniqueSensorById(sensors, 31023, "MultiTileEntityKiloGibblometer");
    }

    private static void assertUniqueSensorByClass(
            List<MachineCatalogEntry> sensors, String legacyClass, SensorMeasurementKind expected) {
        List<MachineCatalogEntry> matches = sensors.stream()
                .filter(entry -> legacyClass.equals(entry.legacyClass()))
                .toList();
        assertEquals(1, matches.size(),
                "expected a unique SENSOR catalog entry for legacyClass " + legacyClass);
        MachineCatalogEntry entry = matches.get(0);
        assertEquals(MachineFamily.SENSOR, entry.family(),
                "legacyClass " + legacyClass + " must belong to the SENSOR family");
        assertEquals(expected,
                SensorMeasurementKind.ofLegacyClass(entry.legacyClass()).orElseThrow(),
                "legacyClass " + legacyClass + " must map to " + expected);
    }

    private static void assertUniqueSensorById(
            List<MachineCatalogEntry> sensors, int legacyId, String legacyClass) {
        List<MachineCatalogEntry> matches = sensors.stream()
                .filter(entry -> entry.legacyId() == legacyId)
                .toList();
        assertEquals(1, matches.size(),
                "expected a unique SENSOR catalog entry for legacyId " + legacyId);
        MachineCatalogEntry entry = matches.get(0);
        assertEquals(MachineFamily.SENSOR, entry.family(),
                "legacyId " + legacyId + " must belong to the SENSOR family");
        assertEquals(legacyClass, entry.legacyClass(),
                "legacyId " + legacyId + " must be " + legacyClass);
    }

    // ------------------------------------------------------------------
    // Divisors
    // ------------------------------------------------------------------

    @Test
    void pressureDivisorsMatchLegacySemantics() {
        assertEquals(1_000L, SensorMeasurementKind.GIBBLOMETER.unitDivisor());
        assertEquals(1_000_000L, SensorMeasurementKind.KILO_GIBBLOMETER.unitDivisor());
    }

    // ------------------------------------------------------------------
    // Independence from the other families
    // ------------------------------------------------------------------

    @Test
    void pressureKindsAreIndependentOfEveryOtherFamily() {
        for (SensorMeasurementKind pressure : EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER)) {
            assertTrue(pressure.isPressureFamily(), pressure + " must be a pressure family");
            assertTrue(!pressure.isItemFamily(), pressure + " must not be an item family");
            assertTrue(!pressure.isContainerFamily(), pressure + " must not be a container family");
            assertTrue(!pressure.isTransportFlowFamily(),
                    pressure + " must not be a transport-flow family");
            assertTrue(!pressure.isWeightFamily(), pressure + " must not be a weight family");
        }
    }

    /**
     * Only the two pressure kinds report {@code isPressureFamily}; every other
     * enum constant must be false. Uses an explicit EnumSet for the expected
     * pressure kinds so any newly added constant is caught.
     */
    @Test
    void isPressureFamilyIsTrueExactlyForTheTwoKinds() {
        Set<SensorMeasurementKind> expected = EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER);
        Set<SensorMeasurementKind> actual = EnumSet.noneOf(SensorMeasurementKind.class);
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isPressureFamily()) {
                actual.add(kind);
            }
        }
        assertEquals(expected, actual);
    }

    /**
     * The pre-existing family classifications must be unchanged for every enum
     * kind: explicit EnumSets pin the exact membership of each classifier.
     */
    @Test
    void legacyFamilyClassificationsAreUnchangedForAllKinds() {
        EnumSet<SensorMeasurementKind> itemFamily = EnumSet.of(
                SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER);
        EnumSet<SensorMeasurementKind> containerFamily = EnumSet.of(
                SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER,
                SensorMeasurementKind.FLUIDOMETER, SensorMeasurementKind.BUCKETOMETER,
                SensorMeasurementKind.KILO_BUCKETOMETER);
        EnumSet<SensorMeasurementKind> transportFlowFamily = EnumSet.of(
                SensorMeasurementKind.ELECTROMETER, SensorMeasurementKind.LASEROMETER, SensorMeasurementKind.TACHOMETER);
        EnumSet<SensorMeasurementKind> weightFamily = EnumSet.of(
                SensorMeasurementKind.WEIGHTOMETER_LIGHT, SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
                SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY);
        EnumSet<SensorMeasurementKind> pressureFamily = EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER);

        EnumSet<SensorMeasurementKind> seenItem = EnumSet.noneOf(SensorMeasurementKind.class);
        EnumSet<SensorMeasurementKind> seenContainer = EnumSet.noneOf(SensorMeasurementKind.class);
        EnumSet<SensorMeasurementKind> seenTransport = EnumSet.noneOf(SensorMeasurementKind.class);
        EnumSet<SensorMeasurementKind> seenWeight = EnumSet.noneOf(SensorMeasurementKind.class);
        EnumSet<SensorMeasurementKind> seenPressure = EnumSet.noneOf(SensorMeasurementKind.class);

        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isItemFamily()) seenItem.add(kind);
            if (kind.isContainerFamily()) seenContainer.add(kind);
            if (kind.isTransportFlowFamily()) seenTransport.add(kind);
            if (kind.isWeightFamily()) seenWeight.add(kind);
            if (kind.isPressureFamily()) seenPressure.add(kind);
        }

        assertEquals(itemFamily, seenItem, "item-family classification changed");
        assertEquals(containerFamily, seenContainer, "container-family classification changed");
        assertEquals(transportFlowFamily, seenTransport, "transport-flow classification changed");
        assertEquals(weightFamily, seenWeight, "weight-family classification changed");
        assertEquals(pressureFamily, seenPressure, "pressure-family classification changed");
    }

    // ------------------------------------------------------------------
    // Non-pressure kinds reject pressureReading
    // ------------------------------------------------------------------

    @Test
    void everyNonPressureKindRejectsPressureReading() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isPressureFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> kind.pressureReading(1L, 1L),
                    kind + " must reject pressureReading");
        }
    }

    // ------------------------------------------------------------------
    // Signed division semantics
    // ------------------------------------------------------------------

    @Test
    void gibblometerDividesBothValueAndMaxByThousand() {
        SensorReading reading = SensorMeasurementKind.GIBBLOMETER.pressureReading(6_000L, 24_000_000_000L);
        assertEquals(6L, reading.value());
        assertEquals(24_000_000L, reading.max());
    }

    @Test
    void kiloGibblometerDividesBothValueAndMaxByMillion() {
        SensorReading reading = SensorMeasurementKind.KILO_GIBBLOMETER
                .pressureReading(24_000_000_000L, 24_000_000_000L);
        assertEquals(24_000L, reading.value());
        assertEquals(24_000L, reading.max());
    }

    /**
     * Signed division: thresholds around the divisor, +/-1, divisor-1, divisor,
     * divisor+1 and the maximum remainder, all truncating toward zero.
     */
    @Test
    void gibblometerSignedDivisionTruncatesTowardZero() {
        long d = SensorMeasurementKind.GIBBLOMETER.unitDivisor();
        assertEquals(0L, SensorMeasurementKind.GIBBLOMETER.pressureReading(0L, 0L).value());
        assertEquals(0L, SensorMeasurementKind.GIBBLOMETER.pressureReading(1L, 0L).value());
        assertEquals(-0L, SensorMeasurementKind.GIBBLOMETER.pressureReading(-1L, 0L).value());
        assertEquals(0L, SensorMeasurementKind.GIBBLOMETER.pressureReading(d - 1, 0L).value());
        assertEquals(1L, SensorMeasurementKind.GIBBLOMETER.pressureReading(d, 0L).value());
        assertEquals(1L, SensorMeasurementKind.GIBBLOMETER.pressureReading(d + 1, 0L).value());
        assertEquals(-0L, SensorMeasurementKind.GIBBLOMETER.pressureReading(-(d - 1), 0L).value());
        assertEquals(-1L, SensorMeasurementKind.GIBBLOMETER.pressureReading(-d, 0L).value());
        assertEquals(-1L, SensorMeasurementKind.GIBBLOMETER.pressureReading(-(d + 1), 0L).value());
    }

    @Test
    void kiloGibblometerSignedDivisionTruncatesTowardZero() {
        long d = SensorMeasurementKind.KILO_GIBBLOMETER.unitDivisor();
        assertEquals(0L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(0L, 0L).value());
        assertEquals(0L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(1L, 0L).value());
        assertEquals(0L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(-1L, 0L).value());
        assertEquals(0L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(d - 1, 0L).value());
        assertEquals(1L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(d, 0L).value());
        assertEquals(1L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(d + 1, 0L).value());
        assertEquals(0L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(-(d - 1), 0L).value());
        assertEquals(-1L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(-d, 0L).value());
        assertEquals(-1L, SensorMeasurementKind.KILO_GIBBLOMETER.pressureReading(-(d + 1), 0L).value());
    }

    /** The max channel is divided with the same signed, toward-zero rule. */
    @Test
    void pressureReadingDividesMaxWithSameSignedRule() {
        long d = SensorMeasurementKind.KILO_GIBBLOMETER.unitDivisor();
        SensorReading negativeMax = SensorMeasurementKind.KILO_GIBBLOMETER
                .pressureReading(0L, -(d + 1));
        assertEquals(0L, negativeMax.value());
        assertEquals(-1L, negativeMax.max());

        SensorReading positiveMax = SensorMeasurementKind.KILO_GIBBLOMETER
                .pressureReading(0L, d + 1);
        assertEquals(0L, positiveMax.value());
        assertEquals(1L, positiveMax.max());
    }

    // ------------------------------------------------------------------
    // Real raw catalog maximum
    // ------------------------------------------------------------------

    @Test
    void realRawCatalogMaximumProducesGibblAndKiloGibblFigures() {
        SensorReading gibbl = SensorMeasurementKind.GIBBLOMETER
                .pressureReading(RAW_CATALOG_MAX, RAW_CATALOG_MAX);
        assertEquals(24_000_000L, gibbl.value());
        assertEquals(24_000_000L, gibbl.max());

        SensorReading kiloGibbl = SensorMeasurementKind.KILO_GIBBLOMETER
                .pressureReading(RAW_CATALOG_MAX, RAW_CATALOG_MAX);
        assertEquals(24_000L, kiloGibbl.value());
        assertEquals(24_000L, kiloGibbl.max());
    }

    // ------------------------------------------------------------------
    // Long.MIN/MAX conversion then clamp inside SensorState.tick
    // ------------------------------------------------------------------

    @Test
    void longExtremesRemainLongThroughConversionBeforeClamp() {
        for (SensorMeasurementKind kind : EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER)) {
            long d = kind.unitDivisor();

            SensorReading minMax = kind.pressureReading(Long.MIN_VALUE, Long.MAX_VALUE);
            assertEquals(Long.MIN_VALUE / d, minMax.value());
            assertEquals(Long.MAX_VALUE / d, minMax.max());
            assertTrue(minMax.value() < Integer.MIN_VALUE);
            assertTrue(minMax.max() > Integer.MAX_VALUE);

            SensorReading maxMin = kind.pressureReading(Long.MAX_VALUE, Long.MIN_VALUE);
            assertEquals(Long.MAX_VALUE / d, maxMin.value());
            assertEquals(Long.MIN_VALUE / d, maxMin.max());
            assertTrue(maxMin.value() > Integer.MAX_VALUE);
            assertTrue(maxMin.max() < Integer.MIN_VALUE);
        }
    }

    @Test
    void sensorStateTickClampsConvertedPressureSamplesToIntRange() {
        for (SensorMeasurementKind kind : EnumSet.of(
                SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER)) {
            SensorState state = new SensorState();

            SensorReading minMax = kind.pressureReading(Long.MIN_VALUE, Long.MAX_VALUE);
            state.tick(minMax.value(), minMax.max());
            assertEquals(Integer.MIN_VALUE, state.currentValue());
            assertEquals(Integer.MAX_VALUE, state.currentMax());

            SensorReading maxMin = kind.pressureReading(Long.MAX_VALUE, Long.MIN_VALUE);
            state.tick(maxMin.value(), maxMin.max());
            assertEquals(Integer.MAX_VALUE, state.currentValue());
            assertEquals(Integer.MIN_VALUE, state.currentMax());

            SensorReading big = SensorMeasurementKind.GIBBLOMETER
                    .pressureReading(RAW_CATALOG_MAX, RAW_CATALOG_MAX);
            state.tick(big.value(), big.max());
            assertEquals(24_000_000, state.currentValue());
            assertEquals(24_000_000, state.currentMax());
        }
    }

    // ------------------------------------------------------------------
    // SensorState averaging / latest-max after converted pressure samples
    // ------------------------------------------------------------------

    /**
     * Averaging behaviour with differing value and max channels: length-1
     * tracks the latest sample; length-2 averages values while currentMax
     * reports the latest max.
     */
    @Test
    void averagingRetainsBehaviorAfterConvertedPressureSamples() {
        SensorState state = new SensorState();

        SensorReading first = SensorMeasurementKind.GIBBLOMETER.pressureReading(6_000L, 10_000L);
        state.tick(first.value(), first.max());
        assertEquals(6L, state.currentValue());
        assertEquals(10L, state.currentMax());

        SensorReading second = SensorMeasurementKind.GIBBLOMETER.pressureReading(12_000L, 20_000L);
        state.tick(second.value(), second.max());
        assertEquals(12L, state.currentValue(), "length-1 window tracks the latest sample");
        assertEquals(20L, state.currentMax(), "length-1 window tracks the latest max");

        SensorState windowed = new SensorState();
        windowed.setAveragingLength(2);
        windowed.tick(first.value(), first.max());
        assertEquals(3L, windowed.currentValue());
        assertEquals(10L, windowed.currentMax());
        windowed.tick(second.value(), second.max());
        assertEquals((6L + 12L) / 2L, windowed.currentValue());
        assertEquals(20L, windowed.currentMax(), "max is the latest sample, not averaged");
    }

    // ------------------------------------------------------------------
    // Total-vs-per-channel: 600 + 600 == 1 Gibbl
    // ------------------------------------------------------------------

    /**
     * A raw total of 600+600 == 1200 converts to 1 Gibbl because the divisor
     * is applied to the TOTAL, never per channel.
     */
    @Test
    void totalOf600Plus600ConvertsTo1GibblNotPerChannel() {
        SensorReading total = SensorMeasurementKind.GIBBLOMETER.pressureReading(600L + 600L, 0L);
        assertEquals(1L, total.value(),
                "1200 total divided once by 1000 is 1 Gibbl (integer division)");

        long perChannel = 600L / 1_000L + 600L / 1_000L;
        assertEquals(0L, perChannel);
        assertTrue(total.value() != perChannel,
                "total division must be applied once, not per channel");
    }

    // ------------------------------------------------------------------
    // Real fluid-pipe catalog envelope
    // ------------------------------------------------------------------

    @Test
    void fluidPipeCatalogHasExpectedShape() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        List<TransportCatalogEntry> pipes = catalog.entries(TransportKind.FLUID_PIPE);

        assertEquals(280, pipes.size(), "expected 280 FLUID_PIPE entries");
        assertEquals(40 * FLUID_PIPE_VARIANTS.size(), pipes.size(),
                "280 entries = 40 materials x 7 variants");

        // Each variant has exactly 40 entries.
        for (String variant : FLUID_PIPE_VARIANTS) {
            long count = pipes.stream()
                    .filter(entry -> variant.equals(entry.variant()))
                    .count();
            assertEquals(40L, count, "variant " + variant + " must have 40 entries");
        }
    }

    @Test
    void fluidPipeChannelCountsMatchVariants() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        List<TransportCatalogEntry> pipes = catalog.entries(TransportKind.FLUID_PIPE);

        for (TransportCatalogEntry entry : pipes) {
            int expectedChannels = switch (entry.variant()) {
                case "tiny", "small", "medium", "large", "huge" -> 1;
                case "quadruple" -> 4;
                case "nonuple" -> 9;
                default -> throw new IllegalArgumentException(
                        "unexpected fluid-pipe variant: " + entry.variant());
            };
            assertEquals(expectedChannels, entry.channelCount(),
                    entry.id() + " channelCount must be " + expectedChannels);
        }
    }

    /**
     * channelCount * capacity must fit in a long and stay under the real raw
     * catalog maximum of 24 billion; the nonuple variant's maximum is 18 billion.
     */
    @Test
    void fluidPipeCapacityTimesChannelsFitsLongAndRespectsCatalogMaximums() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        List<TransportCatalogEntry> pipes = catalog.entries(TransportKind.FLUID_PIPE);

        long largestTotal = 0L;
        long nonupleMaxTotal = 0L;
        for (TransportCatalogEntry entry : pipes) {
            long total = Math.multiplyExact(entry.capacity(), (long) entry.channelCount());
            assertTrue(total >= 0L,
                    entry.id() + " capacity*channels must be non-negative");
            assertTrue(total <= RAW_CATALOG_MAX,
                    entry.id() + " capacity*channels exceeds raw catalog maximum "
                            + RAW_CATALOG_MAX + ": " + total);
            largestTotal = Math.max(largestTotal, total);
            if ("nonuple".equals(entry.variant())) {
                nonupleMaxTotal = Math.max(nonupleMaxTotal, total);
            }
        }
        assertTrue(largestTotal > 0L, "expected at least one positive capacity*channels total");
        assertEquals(24_000_000_000L, largestTotal,
                "largest capacity*channels total must equal the raw catalog maximum");
        assertEquals(18_000_000_000L, nonupleMaxTotal,
                "nonuple variant capacity*channels must equal 18 billion");
    }
}
