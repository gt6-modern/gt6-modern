// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;

/**
 * Platform measurement for the five container-backed B04 sensor families.
 *
 * <p>The production method takes the kind explicitly and a single relevant
 * source; it selects the source from the kind only, so there is never a
 * fluid-before-item fallback. Handlers are read-only: no insert/extract or
 * fill/drain is invoked, and the source that does not belong to the kind is
 * never touched (not even read). All accumulation uses {@code long} so two or
 * more int-max tanks cannot overflow.</p>
 *
 * <p>Non-container kinds (the world-backed Chronometer, PlayerCounter and
 * TPSmeter) are rejected here rather than being guessed as item or fluid
 * sources; this method only accepts the families for which
 * {@link SensorMeasurementKind#isContainerFamily()} is true.</p>
 */
final class SensorContainerMeasurements {
    private SensorContainerMeasurements() {
    }

    /**
     * Samples one container-backed family.
     *
     * @param kind   the resolved family; must return true from
     *               {@link SensorMeasurementKind#isContainerFamily()}
     * @param items  item source, consulted only for ITEMOMETER/STACKOMETER
     * @param fluids fluid source, consulted only for the fluid families
     * @return value/max in the family's own unit; {@code (0, 0)} when the
     *         source relevant to {@code kind} is absent
     * @throws IllegalArgumentException when {@code kind} is not a container
     *         family, so a non-container source is never measured as a guess
     */
    static SensorReading measure(SensorMeasurementKind kind, IItemHandler items, IFluidHandler fluids) {
        if (!kind.isContainerFamily()) {
            throw new IllegalArgumentException(
                "not a container family: " + kind + " (" + kind.legacyClass() + ")");
        }
        return switch (kind) {
            case ITEMOMETER -> measureItems(items, false);
            case STACKOMETER -> measureItems(items, true);
            case FLUIDOMETER, BUCKETOMETER, KILO_BUCKETOMETER -> measureFluids(fluids, kind.unitDivisor());
            default -> throw new IllegalArgumentException(
                "not a container family: " + kind + " (" + kind.legacyClass() + ")");
        };
    }

    /**
     * Item-family sampling. ITEMOMETER sums stack counts and slot limits;
     * STACKOMETER counts nonempty stacks and uses the exposed slot count as
     * max (legacy {@code getCurrentMax} returns {@code getSizeInventory()}, not
     * the per-slot stack limits).
     */
    private static SensorReading measureItems(IItemHandler items, boolean countStacks) {
        if (items == null) return SensorReading.ZERO;
        long value = 0;
        int slots = items.getSlots();
        if (countStacks) {
            for (int slot = 0; slot < slots; slot++) {
                if (items.getStackInSlot(slot).getCount() > 0) value += 1;
            }
            return new SensorReading(value, slots);
        }
        long max = 0;
        for (int slot = 0; slot < slots; slot++) {
            value += items.getStackInSlot(slot).getCount();
            max += items.getSlotLimit(slot);
        }
        return new SensorReading(value, max);
    }

    /**
     * Sums every tank first, then divides the <em>totals</em>. Dividing
     * per-tank would truncate each tank independently and change the result,
     * so both value and capacity are divided exactly once at the end by
     * {@code divisor} (the kind's {@code unitDivisor}).
     */
    private static SensorReading measureFluids(IFluidHandler fluids, long divisor) {
        if (fluids == null) return SensorReading.ZERO;
        long value = 0;
        long max = 0;
        int tanks = fluids.getTanks();
        for (int tank = 0; tank < tanks; tank++) {
            value += fluids.getFluidInTank(tank).getAmount();
            max += fluids.getTankCapacity(tank);
        }
        return new SensorReading(value / divisor, max / divisor);
    }
}
