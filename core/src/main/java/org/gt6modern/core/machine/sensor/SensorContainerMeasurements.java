// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;

/**
 * Pure container maths for the five B04 container-backed sensor families
 * (the two item sources and the three fluid sources), extracted from the
 * platform-specific measurement code so that it can live in this
 * Minecraft-free core package.
 *
 * <p>This class is pure arithmetic over caller-supplied callbacks. It never
 * touches a platform capability, never reads a block, and never guesses a
 * source: every method validates the requested {@link SensorMeasurementKind}
 * family before invoking any callback and throws
 * {@link IllegalArgumentException} for a kind it does not own.</p>
 *
 * <p>All accumulation uses {@code long}. Known int-slot / int-provider
 * constraints keep the supported running sums within {@code long}, so no
 * clamping, saturation or arbitrary-precision arithmetic is applied. The
 * existing signed accumulation and sum-before-divide rules are preserved.
 * The platform supplies its exposed per-slot limits.</p>
 */
public final class SensorContainerMeasurements {
    private SensorContainerMeasurements() {
    }

    /**
     * Dense item sampling. Sums the full quantity of every exposed slot and
     * sums the per-slot limit of every exposed slot.
     *
     * @param kind      must be {@link SensorMeasurementKind#ITEMOMETER} or
     *                  {@link SensorMeasurementKind#STACKOMETER}
     * @param slots     exposed slot count; {@code 0} returns {@code (0, 0)}
     * @param quantity  per-slot full item quantity; called once per slot in
     *                  {@code [0, slots)}
     * @param slotLimit per-slot item limit; called once per slot in
     *                  {@code [0, slots)}
     * @return STACK family: value = count of slots with {@code quantity > 0},
     *         max = {@code slots}; {@code slotLimit} is never called for STACK.
     *         ITEM family: value = sum of {@code quantity}, max = sum of
     *         {@code slotLimit}
     * @throws IllegalArgumentException if {@code kind} is not an item family,
     *         thrown before any callback
     */
    public static SensorReading measureItems(
        SensorMeasurementKind kind,
        int slots,
        IntToLongFunction quantity,
        IntUnaryOperator slotLimit
    ) {
        if (!kind.isItemFamily()) {
            throw new IllegalArgumentException(
                "not an item family: " + kind + " (" + kind.legacyClass() + ")");
        }
        if (kind == SensorMeasurementKind.STACKOMETER) {
            long value = 0;
            for (int slot = 0; slot < slots; slot++) {
                if (quantity.applyAsLong(slot) > 0) value += 1;
            }
            return new SensorReading(value, slots);
        }
        long value = 0;
        long max = 0;
        for (int slot = 0; slot < slots; slot++) {
            value += quantity.applyAsLong(slot);
            max += slotLimit.applyAsInt(slot);
        }
        return new SensorReading(value, max);
    }

    /**
     * Sparse item sampling driven by an ascending nonempty-slot cursor.
     *
     * <p>The cursor is the caller's trusted pool cursor: it returns the next
     * slot index at or after {@code fromInclusive} that has positive quantity,
     * or {@code -1} when none exists. Iteration starts at
     * {@code fromInclusive = 0} and, after a valid active index, continues at
     * {@code index + 1}, ignoring any cursor result outside
     * {@code [0, slots)}.</p>
     *
     * <p>{@code visibleQuantity} is the platform's already-gated full long
     * quantity (zero for a hidden or otherwise empty active slot); this method
     * reads it exactly once per encountered in-bounds active slot and does not
     * reimplement Minecraft visibility.</p>
     *
     * @param kind              must be {@link SensorMeasurementKind#ITEMOMETER}
     *                          or {@link SensorMeasurementKind#STACKOMETER}
     * @param slots             exposed slot count; {@code 0} returns
     *                          {@link SensorReading#ZERO} without invoking any
     *                          callback, including the cursor
     * @param nextNonEmptySlot  ascending cursor, see above
     * @param visibleQuantity   per-slot gated full quantity
     * @param slotLimit         per-slot item limit
     * @return STACK family: value = count of active slots with
     *         {@code visibleQuantity > 0}, max = {@code slots};
     *         {@code slotLimit} is never called. ITEM family: value = sum of
     *         visible quantities; max = sum of {@code slotLimit} over every
     *         exposed slot including tombstones, independent of the active
     *         count.
     * @throws IllegalArgumentException if {@code kind} is not an item family,
     *         thrown before any callback
     */
    public static SensorReading measureSparseItems(
        SensorMeasurementKind kind,
        int slots,
        IntUnaryOperator nextNonEmptySlot,
        IntToLongFunction visibleQuantity,
        IntUnaryOperator slotLimit
    ) {
        if (!kind.isItemFamily()) {
            throw new IllegalArgumentException(
                "not an item family: " + kind + " (" + kind.legacyClass() + ")");
        }
        if (slots == 0) return SensorReading.ZERO;
        if (kind == SensorMeasurementKind.STACKOMETER) {
            long value = 0;
            int slot = nextNonEmptySlot.applyAsInt(0);
            while (slot >= 0 && slot < slots) {
                if (visibleQuantity.applyAsLong(slot) > 0) value += 1;
                slot = nextNonEmptySlot.applyAsInt(slot + 1);
            }
            return new SensorReading(value, slots);
        }
        long value = 0;
        int slot = nextNonEmptySlot.applyAsInt(0);
        while (slot >= 0 && slot < slots) {
            value += visibleQuantity.applyAsLong(slot);
            slot = nextNonEmptySlot.applyAsInt(slot + 1);
        }
        long max = 0;
        for (int s = 0; s < slots; s++) {
            max += slotLimit.applyAsInt(s);
        }
        return new SensorReading(value, max);
    }

    /**
     * Fluid sampling. Sums the amount and the capacity of every tank in
     * {@code long}, then divides each summed total exactly once by the kind's
     * {@link SensorMeasurementKind#unitDivisor()}. Dividing per tank would
     * truncate each tank independently and change the result, so the totals are
     * divided only at the end.
     *
     * @param kind     must be {@link SensorMeasurementKind#FLUIDOMETER},
     *                 {@link SensorMeasurementKind#BUCKETOMETER} or
     *                 {@link SensorMeasurementKind#KILO_BUCKETOMETER}
     * @param tanks    tank count; {@code 0} returns {@code (0, 0)}
     * @param amount   per-tank fluid amount; called once per tank in
     *                 {@code [0, tanks)}
     * @param capacity per-tank capacity; called once per tank in
     *                 {@code [0, tanks)}
     * @return {@code (sum(amount) / divisor, sum(capacity) / divisor)}
     * @throws IllegalArgumentException if {@code kind} is not one of the three
     *         fluid families, thrown before any callback
     */
    public static SensorReading measureFluids(
        SensorMeasurementKind kind,
        int tanks,
        IntToLongFunction amount,
        IntToLongFunction capacity
    ) {
        if (kind != SensorMeasurementKind.FLUIDOMETER
            && kind != SensorMeasurementKind.BUCKETOMETER
            && kind != SensorMeasurementKind.KILO_BUCKETOMETER) {
            throw new IllegalArgumentException(
                "not a fluid family: " + kind + " (" + kind.legacyClass() + ")");
        }
        long value = 0;
        long max = 0;
        for (int tank = 0; tank < tanks; tank++) {
            value += amount.applyAsLong(tank);
            max += capacity.applyAsLong(tank);
        }
        long divisor = kind.unitDivisor();
        return new SensorReading(value / divisor, max / divisor);
    }

    /**
     * Block-fluid reading. Converts an already-resolved mB amount by the kind's
     * {@link SensorMeasurementKind#unitDivisor()}; the max is always
     * {@code 0}, preserving the legacy block fallback's maximum.
     *
     * <p>Block identity, block source lookup and the vanilla-Kilo-versus-
     * still-fluid decision belong to the platform layer: this method receives
     * only the resolved amount and never inspects a block.</p>
     *
     * @param kind     must be {@link SensorMeasurementKind#FLUIDOMETER},
     *                 {@link SensorMeasurementKind#BUCKETOMETER} or
     *                 {@link SensorMeasurementKind#KILO_BUCKETOMETER}
     * @param amountMb resolved fluid amount in mB
     * @return {@code (amountMb / divisor, 0)}
     * @throws IllegalArgumentException if {@code kind} is not one of the three
     *         fluid families
     */
    public static SensorReading blockFluidReading(SensorMeasurementKind kind, long amountMb) {
        if (kind != SensorMeasurementKind.FLUIDOMETER
            && kind != SensorMeasurementKind.BUCKETOMETER
            && kind != SensorMeasurementKind.KILO_BUCKETOMETER) {
            throw new IllegalArgumentException(
                "not a fluid family: " + kind + " (" + kind.legacyClass() + ")");
        }
        return new SensorReading(amountMb / kind.unitDivisor(), 0L);
    }
}
