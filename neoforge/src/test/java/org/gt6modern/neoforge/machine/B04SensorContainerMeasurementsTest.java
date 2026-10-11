// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.junit.jupiter.api.Test;

/**
 * Container-only measurement tests using hand-written handlers (no Mockito,
 * no new dependencies). Covers mixed sources, item slot limits, stack counts
 * at the 1/63/64/empty boundaries, multi-tank division order (value and
 * capacity), large totals, absent sources and read-only behaviour.
 */
class B04SensorContainerMeasurementsTest {

    /**
     * Read-only item handler. Distinct counters allow tests to prove that the
     * wrong-side handler was never even READ; every mutating method fails the
     * test if it is ever invoked.
     */
    private static final class FakeItemHandler implements IItemHandler {
        private final List<ItemStack> stacks;
        private final List<Integer> limits;
        final AtomicInteger reads = new AtomicInteger();

        FakeItemHandler(List<ItemStack> stacks, List<Integer> limits) {
            assertEquals(stacks.size(), limits.size(), "fixture must supply one limit per slot");
            this.stacks = new ArrayList<>(stacks);
            this.limits = new ArrayList<>(limits);
        }

        @Override public int getSlots() { reads.incrementAndGet(); return stacks.size(); }
        @Override public ItemStack getStackInSlot(int slot) { reads.incrementAndGet(); return stacks.get(slot); }
        @Override public int getSlotLimit(int slot) { reads.incrementAndGet(); return limits.get(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { reads.incrementAndGet(); return true; }

        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            throw new AssertionError("item handler must not be mutated");
        }

        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            throw new AssertionError("item handler must not be mutated");
        }
    }

    /**
     * Read-only fluid handler with the same read/mutation guarantees as
     * {@link FakeItemHandler}.
     */
    private static final class FakeFluidHandler implements IFluidHandler {
        private final List<FluidStack> contents;
        private final List<Integer> capacities;
        final AtomicInteger reads = new AtomicInteger();

        FakeFluidHandler(List<FluidStack> contents, List<Integer> capacities) {
            assertEquals(contents.size(), capacities.size(), "fixture must supply one capacity per tank");
            this.contents = new ArrayList<>(contents);
            this.capacities = new ArrayList<>(capacities);
        }

        @Override public int getTanks() { reads.incrementAndGet(); return contents.size(); }
        @Override public FluidStack getFluidInTank(int tank) { reads.incrementAndGet(); return contents.get(tank); }
        @Override public int getTankCapacity(int tank) { reads.incrementAndGet(); return capacities.get(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { reads.incrementAndGet(); return true; }

        @Override public int fill(FluidStack resource, FluidAction action) {
            throw new AssertionError("fluid handler must not be mutated");
        }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            throw new AssertionError("fluid handler must not be mutated");
        }

        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            throw new AssertionError("fluid handler must not be mutated");
        }
    }

    private static ItemStack count(int n) {
        return new ItemStack(Items.STONE, n);
    }

    private static FluidStack mb(int amount) {
        return new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amount);
    }

    // ------------------------------------------------------------------
    // Item families
    // ------------------------------------------------------------------

    @Test
    void itemometerSumsCountsAndExposedSlotLimits() {
        FakeItemHandler items = new FakeItemHandler(
                List.of(count(1), count(63), count(64), ItemStack.EMPTY),
                List.of(11, 64, 64, 64));
        SensorReading reading = SensorContainerMeasurements.measure(
                SensorMeasurementKind.ITEMOMETER, items, null);
        assertEquals(128L, reading.value());
        assertEquals(11L + 64L + 64L + 64L, reading.max(),
                "max must sum the exposed per-slot limits, including a non-64 limit");
        assertTrue(items.reads.get() > 0, "item source must actually be read");
    }

    @Test
    void itemometerHonoursVaryingSlotLimits() {
        FakeItemHandler items = new FakeItemHandler(
                List.of(count(5), count(5), count(5)),
                List.of(1, 16, 64));
        SensorReading reading = SensorContainerMeasurements.measure(
                SensorMeasurementKind.ITEMOMETER, items, null);
        assertEquals(15L, reading.value());
        assertEquals(81L, reading.max());
    }

    @Test
    void stackometerCountsNonemptyStacksAndMaxIsExposedSlotCount() {
        FakeItemHandler items = new FakeItemHandler(
                List.of(count(1), count(63), count(64), ItemStack.EMPTY),
                List.of(64, 64, 64, 64));
        SensorReading reading = SensorContainerMeasurements.measure(
                SensorMeasurementKind.STACKOMETER, items, null);
        assertEquals(3L, reading.value(), "1/63/64 count as stacks, empty does not");
        assertEquals(4L, reading.max(), "max is the exposed slot count, not summed slot limits");
    }

    @Test
    void itemFamiliesIgnoreASuppliedFluidHandler() {
        FakeItemHandler items = new FakeItemHandler(List.of(count(7)), List.of(64));
        FakeFluidHandler fluids = new FakeFluidHandler(List.of(mb(5_000)), List.of(10_000));

        SensorReading itemometer = SensorContainerMeasurements.measure(
                SensorMeasurementKind.ITEMOMETER, items, fluids);
        assertEquals(7L, itemometer.value());
        assertEquals(64L, itemometer.max());

        SensorReading stackometer = SensorContainerMeasurements.measure(
                SensorMeasurementKind.STACKOMETER, items, fluids);
        assertEquals(1L, stackometer.value());
        assertEquals(1L, stackometer.max());

        assertEquals(0, fluids.reads.get(), "item families must not even read the fluid handler");
    }

    // ------------------------------------------------------------------
    // Fluid families
    // ------------------------------------------------------------------

    @Test
    void fluidFamiliesIgnoreASuppliedItemHandler() {
        FakeItemHandler items = new FakeItemHandler(List.of(count(64)), List.of(64));
        FakeFluidHandler fluids = new FakeFluidHandler(
                List.of(mb(1_000), mb(2_000)), List.of(4_000, 4_000));

        assertEquals(3_000L, SensorContainerMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, items, fluids).value());
        assertEquals(3L, SensorContainerMeasurements.measure(
                SensorMeasurementKind.BUCKETOMETER, items, fluids).value());
        assertEquals(0L, SensorContainerMeasurements.measure(
                SensorMeasurementKind.KILO_BUCKETOMETER, items, fluids).value());

        assertEquals(0, items.reads.get(), "fluid families must not even read the item handler");
    }

    @Test
    void fluidometerSumsAllTanksInMillibuckets() {
        FakeFluidHandler fluids = new FakeFluidHandler(
                List.of(mb(1_000), mb(2_000), FluidStack.EMPTY),
                List.of(4_000, 4_000, 4_000));
        SensorReading reading = SensorContainerMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, null, fluids);
        assertEquals(3_000L, reading.value(), "empty tank contributes 0 mB");
        assertEquals(12_000L, reading.max(), "empty tank still contributes its capacity");
    }

    /**
     * 999 + 999 mB: sum-then-divide gives bucket value 1, whereas per-tank
     * division would give 0 + 0 = 0. Capacities 999 + 999 divide to 1 (not
     * 0 + 0), pinning capacity division order too.
     */
    @Test
    void bucketDivisionAppliesToSummedTotalValueAndCapacity() {
        FakeFluidHandler fluids = new FakeFluidHandler(
                List.of(mb(999), mb(999)), List.of(999, 999));

        SensorReading buckets = SensorContainerMeasurements.measure(
                SensorMeasurementKind.BUCKETOMETER, null, fluids);
        assertEquals(1L, buckets.value(), "sum 1998 / 1000 = 1, not per-tank 0 + 0");
        assertEquals(1L, buckets.max(), "sum 1998 / 1000 = 1, not per-tank 0 + 0");

        SensorReading fluidometer = SensorContainerMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, null, fluids);
        assertEquals(1_998L, fluidometer.value());
        assertEquals(1_998L, fluidometer.max());
    }

    @Test
    void kiloBucketDivisionAppliesToSummedTotalValueAndCapacity() {
        FakeFluidHandler fluids = new FakeFluidHandler(
                List.of(mb(600_000), mb(600_000)), List.of(999_999, 999_999));
        SensorReading reading = SensorContainerMeasurements.measure(
                SensorMeasurementKind.KILO_BUCKETOMETER, null, fluids);
        assertEquals(1L, reading.value(), "sum 1_200_000 / 1_000_000 = 1, not per-tank 0 + 0");
        assertEquals(1L, reading.max(), "sum 1_999_998 / 1_000_000 = 1, not per-tank 0 + 0");
    }

    @Test
    void largeFluidTotalsDoNotOverflow() {
        int intMax = Integer.MAX_VALUE;
        FakeFluidHandler fluids = new FakeFluidHandler(
                List.of(mb(intMax), mb(intMax), mb(intMax)),
                List.of(intMax, intMax, intMax));

        SensorReading fluidometer = SensorContainerMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, null, fluids);
        assertEquals(3L * intMax, fluidometer.value(), "long accumulation, not int overflow");
        assertEquals(3L * intMax, fluidometer.max());

        SensorReading kiloBuckets = SensorContainerMeasurements.measure(
                SensorMeasurementKind.KILO_BUCKETOMETER, null, fluids);
        assertEquals((3L * intMax) / 1_000_000L, kiloBuckets.value());
        assertEquals((3L * intMax) / 1_000_000L, kiloBuckets.max());
    }

    @Test
    void zeroSlotsAndZeroTanksReportZero() {
        FakeItemHandler noItems = new FakeItemHandler(List.of(), List.of());
        FakeFluidHandler noFluids = new FakeFluidHandler(List.of(), List.of());
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.ITEMOMETER, noItems, null));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.STACKOMETER, noItems, null));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.FLUIDOMETER, null, noFluids));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.BUCKETOMETER, null, noFluids));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.KILO_BUCKETOMETER, null, noFluids));
    }

    @Test
    void absentRelevantSourceReportsZeroWithoutTouchingTheOther() {
        FakeItemHandler items = new FakeItemHandler(List.of(count(64)), List.of(64));
        FakeFluidHandler fluids = new FakeFluidHandler(List.of(mb(4_000)), List.of(8_000));

        // Null relevant source, wrong-side source supplied:
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.ITEMOMETER, null, fluids));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.STACKOMETER, null, fluids));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.FLUIDOMETER, items, null));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.BUCKETOMETER, items, null));
        assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measure(SensorMeasurementKind.KILO_BUCKETOMETER, items, null));

        assertEquals(0, fluids.reads.get(), "a null item source must not fall back to fluids");
        assertEquals(0, items.reads.get(), "a null fluid source must not fall back to items");

        // No handlers at all (container families only; non-container kinds are
        // rejected with IllegalArgumentException and covered in B04WorldSensorRuntimeTest):
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (!kind.isContainerFamily()) continue;
            assertEquals(SensorReading.ZERO, SensorContainerMeasurements.measure(kind, null, null));
        }
    }
}
