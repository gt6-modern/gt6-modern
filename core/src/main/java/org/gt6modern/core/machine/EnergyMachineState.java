// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyTypeId;

/**
 * Pure-core state machine for energy-producing, energy-consuming and energy-converting
 * GT6 machines: burning boxes, boilers, steam engines, converters, battery boxes and
 * crystal chargers. Owns an internal energy buffer with conservation, explicit loss and
 * pause semantics; platform hosts wire packet capabilities and inventory into it.
 */
public final class EnergyMachineState {
    private EnergyMachineSnapshot state;

    public EnergyMachineState(EnergyMachineSnapshot initialState) {
        this.state = Objects.requireNonNull(initialState, "initialState");
    }

    public static EnergyMachineState idle(
        EnergyTypeId accepted,
        EnergyTypeId emitted,
        long capacityUnits
    ) {
        return new EnergyMachineState(EnergyMachineSnapshot.idle(accepted, emitted, capacityUnits));
    }

    public EnergyMachineState restore(EnergyMachineSnapshot snapshot) {
        state = Objects.requireNonNull(snapshot, "snapshot");
        return this;
    }

    public EnergyMachineSnapshot snapshot() {
        return state;
    }

    /**
     * Advances one tick. {@code fuelAvailable} gates burning-box style fuel consumption;
     * {@code demand} is what downstream is asking for this tick (whole packets only).
     * Returns the packet units that may be emitted this tick; zero when paused or blocked.
     */
    public EnergyTickResult tick(boolean fuelAvailable, long demandUnits) {
        EnergyMachineSnapshot current = state;
        EnergyTypeId accepted = current.acceptedType();
        EnergyTypeId emitted = current.emittedType();
        long stored = current.storedUnits();
        long capacity = current.capacityUnits();
        long efficiency = current.efficiencyBasisPoints();
        long newStored = stored;

        if (fuelAvailable) {
            newStored += current.productionPerTick();
        }
        if (newStored > capacity) {
            long overflow = newStored - capacity;
            newStored = capacity;
            state = current.withStored(newStored).withOverflowDiscarded(overflow);
            return new EnergyTickResult(
                EnergyMachinePhase.OVERFLOW_DISCARDED, overflow, 0, accepted, emitted, state
            );
        }

        long emit = 0;
        if (newStored > 0 && demandUnits > 0) {
            emit = Math.min(newStored, demandUnits);
            long efficiencyLoss = efficiency >= 10000 ? 0
                : (emit * (10000 - efficiency)) / 10000;
            newStored -= emit;
            state = current.withStored(newStored)
                .withConversionLoss(efficiencyLoss)
                .withDemandFulfilled(emit);
            return new EnergyTickResult(
                EnergyMachinePhase.EMITTED, 0, emit, accepted, emitted, state
            );
        }

        state = current.withStored(newStored).withConversionLoss(0).withDemandFulfilled(0);
        EnergyMachinePhase phase = newStored > 0
            ? EnergyMachinePhase.STORED : EnergyMachinePhase.PAUSED;
        return new EnergyTickResult(phase, 0, 0, accepted, emitted, state);
    }

    /** Applies an incoming packet; rejects packets above capacity with a conserved discard. */
    public long receivePacket(long size, long amount, boolean simulate) {
        if (size <= 0 || amount <= 0) return 0;
        long acceptedUnits = Math.multiplyExact(size, amount);
        long room = state.capacityUnits() - state.storedUnits();
        long admitted = Math.min(room, acceptedUnits);
        if (!simulate && admitted > 0) {
            state = state.withStored(state.storedUnits() + admitted);
        }
        return admitted;
    }

    /** True when a downstream receiver accepted a full packet this tick. */
    public boolean emissionDelivered() {
        return state.demandFulfilled() > 0;
    }
}