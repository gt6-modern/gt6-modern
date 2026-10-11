// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pure-arithmetic tests for {@link SensorContainerMeasurements}.
 *
 * <p>These tests exercise only the Minecraft-free core maths and callback
 * boundaries. They do not touch platform capabilities, pools, loot or world
 * state.</p>
 */
class B04ContainerSensorMeasurementsTest {

    @Test
    void nonItemKindsRejectedForDenseItemsBeforeAnyCallback() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isItemFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class, () -> SensorContainerMeasurements.measureItems(
                kind,
                4,
                slot -> fail("dense item quantity callback must not run for " + kind),
                slot -> (int) fail("dense item slotLimit callback must not run for " + kind)));
        }
    }

    @Test
    void nonItemKindsRejectedForSparseItemsBeforeAnyCallback() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isItemFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class, () -> SensorContainerMeasurements.measureSparseItems(
                kind,
                4,
                from -> (int) fail("sparse cursor callback must not run for " + kind),
                slot -> fail("sparse quantity callback must not run for " + kind),
                slot -> (int) fail("sparse slotLimit callback must not run for " + kind)));
        }
    }

    @Test
    void nonFluidKindsRejectedForMeasureFluidsBeforeAnyCallback() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (isFluidFamily(kind)) {
                continue;
            }
            assertThrows(IllegalArgumentException.class, () -> SensorContainerMeasurements.measureFluids(
                kind,
                4,
                tank -> fail("fluid amount callback must not run for " + kind),
                tank -> fail("fluid capacity callback must not run for " + kind)));
        }
    }

    @Test
    void nonFluidKindsRejectedForBlockFluidReading() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (isFluidFamily(kind)) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                () -> SensorContainerMeasurements.blockFluidReading(kind, 1000L));
        }
    }

    @Test
    void denseItemsEmptySlotsInvokeNoCallbackForBothItemKinds() {
        for (SensorMeasurementKind kind : List.of(
            SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            SensorReading reading = SensorContainerMeasurements.measureItems(
                kind,
                0,
                slot -> fail("quantity callback must not run when slots==0 for " + kind),
                slot -> (int) fail("slotLimit callback must not run when slots==0 for " + kind));
            assertEquals(0L, reading.value());
            assertEquals(0L, reading.max());
        }
    }

    @Test
    void denseItemMixedQuantitiesSumExactlyOnceInAscendingOrder() {
        long[] quantities = {1L, 63L, 64L, 0L};
        int[] limits = {1, 16, 64, 99};
        List<Integer> quantityOrder = new ArrayList<>();
        List<Integer> limitOrder = new ArrayList<>();

        SensorReading reading = SensorContainerMeasurements.measureItems(
            SensorMeasurementKind.ITEMOMETER,
            quantities.length,
            slot -> {
                quantityOrder.add(slot);
                return quantities[slot];
            },
            slot -> {
                limitOrder.add(slot);
                return limits[slot];
            });

        assertEquals(128L, reading.value());
        assertEquals(180L, reading.max());
        assertEquals(List.of(0, 1, 2, 3), quantityOrder);
        assertEquals(List.of(0, 1, 2, 3), limitOrder);
    }

    @Test
    void denseStackCountsOnlyPositiveQuantitiesAndNeverTouchesSlotLimit() {
        long[] quantities = {1L, 63L, 64L, 0L, -5L};
        SensorReading reading = SensorContainerMeasurements.measureItems(
            SensorMeasurementKind.STACKOMETER,
            quantities.length,
            slot -> quantities[slot],
            slot -> (int) fail("slotLimit must never be called for STACKOMETER"));
        assertEquals(3L, reading.value());
        assertEquals(5L, reading.max());
    }

    @Test
    void denseItemAggregatesThreeIntMaxQuantitiesWithoutSaturation() {
        long[] quantities = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] limits = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};

        SensorReading reading = SensorContainerMeasurements.measureItems(
            SensorMeasurementKind.ITEMOMETER,
            3,
            slot -> quantities[slot],
            slot -> limits[slot]);

        assertEquals(6442450941L, reading.value());
        assertEquals(6442450941L, reading.max());
    }

    @Test
    void fluidEmptyTanksInvokeNoCallbackForAllThreeFluidKinds() {
        for (SensorMeasurementKind kind : fluidKinds()) {
            SensorReading reading = SensorContainerMeasurements.measureFluids(
                kind,
                0,
                tank -> fail("amount callback must not run when tanks==0 for " + kind),
                tank -> fail("capacity callback must not run when tanks==0 for " + kind));
            assertEquals(0L, reading.value());
            assertEquals(0L, reading.max());
        }
    }

    @Test
    void fluidThreeUnitFixtureDistinctAmountAndCapacityTotals() {
        long[] amounts = {7L, 1993L};
        long[] capacities = {1200L, 1800L};

        SensorReading fluid = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.FLUIDOMETER, 2, tank -> amounts[tank], tank -> capacities[tank]);
        assertEquals(2000L, fluid.value());
        assertEquals(3000L, fluid.max());

        SensorReading bucket = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.BUCKETOMETER, 2, tank -> amounts[tank], tank -> capacities[tank]);
        assertEquals(2L, bucket.value());
        assertEquals(3L, bucket.max());

        SensorReading kilo = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.KILO_BUCKETOMETER, 2, tank -> amounts[tank], tank -> capacities[tank]);
        assertEquals(0L, kilo.value());
        assertEquals(0L, kilo.max());
    }

    @Test
    void fluidBucketUnderOneBucketTruncatesOnlyAfterSumming() {
        long[] amounts = {999L, 999L};
        long[] capacities = {999L, 999L};
        SensorReading reading = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.BUCKETOMETER,
            amounts.length,
            tank -> amounts[tank],
            tank -> capacities[tank]);
        assertEquals(1L, reading.value());
        assertEquals(1L, reading.max());
    }

    @Test
    void fluidKiloUnderOneKiloTruncatesOnlyAfterSumming() {
        long[] amounts = {600_000L, 600_000L};
        long[] capacities = {600_000L, 600_000L};
        SensorReading reading = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.KILO_BUCKETOMETER,
            amounts.length,
            tank -> amounts[tank],
            tank -> capacities[tank]);
        assertEquals(1L, reading.value());
        assertEquals(1L, reading.max());
    }

    @Test
    void fluidAggregatesThreeIntMaxTanksWithoutPerTankRounding() {
        long[] amounts = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        long[] capacities = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};

        SensorReading fluid = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.FLUIDOMETER, 3, tank -> amounts[tank], tank -> capacities[tank]);
        SensorReading bucket = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.BUCKETOMETER, 3, tank -> amounts[tank], tank -> capacities[tank]);
        SensorReading kilo = SensorContainerMeasurements.measureFluids(
            SensorMeasurementKind.KILO_BUCKETOMETER, 3, tank -> amounts[tank], tank -> capacities[tank]);

        assertEquals(6442450941L, fluid.value());
        assertEquals(6442450941L, fluid.max());
        assertEquals(6442450L, bucket.value());
        assertEquals(6442450L, bucket.max());
        assertEquals(6442L, kilo.value());
        assertEquals(6442L, kilo.max());
    }

    @Test
    void sparseItemFollowsAscendingCursorAndRecordsCallbacks() {
        long[] visible = {1000L, 0L, 0L, 0L, 0L, 64L};
        int[] limits = {1, 16, 64, 99, 16, 64};
        int[] cursorTable = {0, 2, 5, -1};
        List<Integer> cursorArgs = new ArrayList<>();
        List<Integer> quantityReads = new ArrayList<>();
        List<Integer> limitReads = new ArrayList<>();

        SensorReading reading = SensorContainerMeasurements.measureSparseItems(
            SensorMeasurementKind.ITEMOMETER,
            6,
            from -> {
                cursorArgs.add(from);
                for (int candidate : cursorTable) {
                    if (candidate >= from) {
                        return candidate;
                    }
                }
                return -1;
            },
            slot -> {
                quantityReads.add(slot);
                return visible[slot];
            },
            slot -> {
                limitReads.add(slot);
                return limits[slot];
            });

        assertEquals(1064L, reading.value());
        assertEquals(260L, reading.max());
        assertEquals(List.of(0, 1, 3, 6), cursorArgs);
        assertEquals(List.of(0, 2, 5), quantityReads);
        assertEquals(List.of(0, 1, 2, 3, 4, 5), limitReads);
    }

    @Test
    void sparseStackCountsActivePositiveQuantitiesAndNeverTouchesSlotLimit() {
        long[] visible = {1000L, 0L, 0L, 0L, 0L, 64L};
        int[] cursorTable = {0, 2, 5, -1};
        List<Integer> quantityReads = new ArrayList<>();

        SensorReading reading = SensorContainerMeasurements.measureSparseItems(
            SensorMeasurementKind.STACKOMETER,
            6,
            from -> {
                for (int candidate : cursorTable) {
                    if (candidate >= from) {
                        return candidate;
                    }
                }
                return -1;
            },
            slot -> {
                quantityReads.add(slot);
                return visible[slot];
            },
            slot -> (int) fail("slotLimit must never be called for sparse STACKOMETER"));

        assertEquals(2L, reading.value());
        assertEquals(6L, reading.max());
        assertEquals(List.of(0, 2, 5), quantityReads);
    }

    @Test
    void sparseItemAllTombstonesSumsEveryLimitWithoutQuantityRead() {
        int[] limits = {1, 16, 64, 99};

        SensorReading reading = SensorContainerMeasurements.measureSparseItems(
            SensorMeasurementKind.ITEMOMETER,
            4,
            from -> -1,
            slot -> fail("quantity must not be read for tombstone-only store"),
            slot -> limits[slot]);

        assertEquals(0L, reading.value());
        assertEquals(180L, reading.max());
    }

    @Test
    void sparseZeroSlotsInvokeNoCallbackForBothItemKinds() {
        for (SensorMeasurementKind kind : List.of(
            SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            SensorReading reading = SensorContainerMeasurements.measureSparseItems(
                kind,
                0,
                from -> (int) fail("cursor must not run when slots==0 for " + kind),
                slot -> fail("quantity must not run when slots==0 for " + kind),
                slot -> (int) fail("slotLimit must not run when slots==0 for " + kind));
            assertEquals(0L, reading.value());
            assertEquals(0L, reading.max());
        }
    }

    @Test
    void sparseCursorResultAtOrAboveSlotsEndsWithoutOutOfBoundsQuantityRead() {
        int[] limits = {1, 16, 64, 99};
        List<Integer> quantityReads = new ArrayList<>();

        SensorReading reading = SensorContainerMeasurements.measureSparseItems(
            SensorMeasurementKind.ITEMOMETER,
            4,
            from -> from == 0 ? 4 : (int) fail("cursor must only be consulted from 0 here"),
            slot -> {
                quantityReads.add(slot);
                return fail("quantity must not be read when cursor result is out of range");
            },
            slot -> limits[slot]);

        assertEquals(0L, reading.value());
        assertEquals(180L, reading.max());
        assertEquals(List.of(), quantityReads);
    }

    @Test
    void sparseThreeIntMaxActiveSlotsAcrossTombstonesStaysRawInReading() {
        int[] cursorTable = {0, 3, 5, -1};
        long[] visible = {Integer.MAX_VALUE, 0L, 0L, Integer.MAX_VALUE, 0L, Integer.MAX_VALUE};
        int[] limits = {7, 11, 13, 17, 19, 23};

        SensorReading reading = SensorContainerMeasurements.measureSparseItems(
            SensorMeasurementKind.ITEMOMETER,
            6,
            from -> {
                for (int candidate : cursorTable) {
                    if (candidate >= from) {
                        return candidate;
                    }
                }
                return -1;
            },
            slot -> visible[slot],
            slot -> limits[slot]);

        assertEquals(6442450941L, reading.value());
        assertEquals(90L, reading.max());

        SensorState state = new SensorState();
        state.tick(reading.value(), reading.max());
        assertEquals(Integer.MAX_VALUE, state.currentValue());
        assertEquals(6442450941L, reading.value());
    }

    @Test
    void blockFluidReadingDividesAmountAndAlwaysHasZeroMax() {
        for (SensorMeasurementKind kind : fluidKinds()) {
            SensorReading zero = SensorContainerMeasurements.blockFluidReading(kind, 0L);
            assertEquals(0L, zero.value());
            assertEquals(0L, zero.max());
        }

        SensorReading fluid1k = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.FLUIDOMETER, 1000L);
        assertEquals(1000L, fluid1k.value());
        assertEquals(0L, fluid1k.max());

        SensorReading bucket1k = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.BUCKETOMETER, 1000L);
        assertEquals(1L, bucket1k.value());
        assertEquals(0L, bucket1k.max());

        SensorReading kilo1k = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.KILO_BUCKETOMETER, 1000L);
        assertEquals(0L, kilo1k.value());
        assertEquals(0L, kilo1k.max());

        SensorReading fluidLarge = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.FLUIDOMETER, 5_000_000_000L);
        assertEquals(5_000_000_000L, fluidLarge.value());
        assertEquals(0L, fluidLarge.max());

        SensorReading bucketLarge = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.BUCKETOMETER, 5_000_000_000L);
        assertEquals(5_000_000L, bucketLarge.value());
        assertEquals(0L, bucketLarge.max());

        SensorReading kiloLarge = SensorContainerMeasurements.blockFluidReading(
            SensorMeasurementKind.KILO_BUCKETOMETER, 5_000_000_000L);
        assertEquals(5000L, kiloLarge.value());
        assertEquals(0L, kiloLarge.max());
    }

    private static boolean isFluidFamily(SensorMeasurementKind kind) {
        return kind == SensorMeasurementKind.FLUIDOMETER
            || kind == SensorMeasurementKind.BUCKETOMETER
            || kind == SensorMeasurementKind.KILO_BUCKETOMETER;
    }

    private static List<SensorMeasurementKind> fluidKinds() {
        return List.of(
            SensorMeasurementKind.FLUIDOMETER,
            SensorMeasurementKind.BUCKETOMETER,
            SensorMeasurementKind.KILO_BUCKETOMETER);
    }
}
