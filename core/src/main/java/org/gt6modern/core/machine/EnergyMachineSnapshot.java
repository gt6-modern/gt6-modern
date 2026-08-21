// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyTypeId;

/** Immutable persistent snapshot of an energy machine's internal buffer and accounting. */
public record EnergyMachineSnapshot(
    EnergyTypeId acceptedType,
    EnergyTypeId emittedType,
    long storedUnits,
    long capacityUnits,
    long productionPerTick,
    long efficiencyBasisPoints,
    long overflowDiscarded,
    long conversionLoss,
    long demandFulfilled,
    int schemaVersion
) {
    public EnergyMachineSnapshot {
        Objects.requireNonNull(acceptedType, "acceptedType");
        Objects.requireNonNull(emittedType, "emittedType");
        if (capacityUnits <= 0) throw new IllegalArgumentException("capacity must be positive");
        if (storedUnits < 0 || storedUnits > capacityUnits) {
            throw new IllegalArgumentException("stored units out of range");
        }
        if (productionPerTick < 0) throw new IllegalArgumentException("production must be non-negative");
        if (efficiencyBasisPoints < 0 || efficiencyBasisPoints > 10000) {
            throw new IllegalArgumentException("efficiency out of range");
        }
        if (overflowDiscarded < 0 || conversionLoss < 0 || demandFulfilled < 0) {
            throw new IllegalArgumentException("accounting fields must be non-negative");
        }
    }

    public static EnergyMachineSnapshot idle(
        EnergyTypeId accepted,
        EnergyTypeId emitted,
        long capacityUnits
    ) {
        return new EnergyMachineSnapshot(accepted, emitted, 0, capacityUnits, 0, 10000, 0, 0, 0, 1);
    }

    public EnergyMachineSnapshot withStored(long value) {
        return new EnergyMachineSnapshot(
            acceptedType, emittedType, value, capacityUnits, productionPerTick,
            efficiencyBasisPoints, overflowDiscarded, conversionLoss, demandFulfilled, schemaVersion
        );
    }

    public EnergyMachineSnapshot withOverflowDiscarded(long value) {
        return new EnergyMachineSnapshot(
            acceptedType, emittedType, storedUnits, capacityUnits, productionPerTick,
            efficiencyBasisPoints, value, conversionLoss, demandFulfilled, schemaVersion
        );
    }

    public EnergyMachineSnapshot withConversionLoss(long value) {
        return new EnergyMachineSnapshot(
            acceptedType, emittedType, storedUnits, capacityUnits, productionPerTick,
            efficiencyBasisPoints, overflowDiscarded, value, demandFulfilled, schemaVersion
        );
    }

    public EnergyMachineSnapshot withDemandFulfilled(long value) {
        return new EnergyMachineSnapshot(
            acceptedType, emittedType, storedUnits, capacityUnits, productionPerTick,
            efficiencyBasisPoints, overflowDiscarded, conversionLoss, value, schemaVersion
        );
    }
}
