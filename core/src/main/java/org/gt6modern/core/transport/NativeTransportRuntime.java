// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyConductionResult;
import org.gt6modern.core.energy.EnergyConductor;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;

/** Pure-core runtime limits shared by every one of the 1,096 transport definitions. */
public final class NativeTransportRuntime {
    private final TransportCatalogEntry definition;
    private final EnergyConductor energyConductor;
    private long usedUnitsThisTick;
    private int redstoneSignal;

    public NativeTransportRuntime(TransportCatalogEntry definition) {
        this.definition = Objects.requireNonNull(definition, "definition");
        EnergyTypeId family = energyFamily(definition.kind()).orElse(null);
        boolean kindLaser = definition.kind() == TransportKind.LASER_WIRE;
        energyConductor = family == null ? null : new EnergyConductor(
            family,
            kindLaser ? Long.MAX_VALUE : definition.maximumPacketSize(),
            kindLaser ? Long.MAX_VALUE : definition.bandwidth(),
            kindLaser ? 0 : definition.perSegmentLoss()
        );
    }

    public TransportCatalogEntry definition() { return definition; }

    public TransportReservation reserve(long offeredUnits, boolean simulate) {
        if (offeredUnits <= 0) {
            throw new IllegalArgumentException("Offered transport units must be positive");
        }
        long limit = switch (definition.kind()) {
            case ITEM_PIPE, FLUID_PIPE -> definition.capacity();
            default -> 0;
        };
        if (limit == 0) return new TransportReservation(0, usedUnitsThisTick);
        long accepted = Math.min(offeredUnits, Math.max(0, limit - usedUnitsThisTick));
        if (!simulate) usedUnitsThisTick = Math.addExact(usedUnitsThisTick, accepted);
        return new TransportReservation(accepted, usedUnitsThisTick);
    }

    public boolean accepts(TransportMediumProperties medium) {
        Objects.requireNonNull(medium, "medium");
        if (definition.kind() != TransportKind.FLUID_PIPE) return false;
        if (definition.maximumTemperature() > 0
                && medium.temperatureKelvin() > definition.maximumTemperature()) return false;
        if (medium.gas() && !definition.hasFlag("GAS_PROOF")) return false;
        if (medium.acid() && !definition.hasFlag("ACID_PROOF")) return false;
        if (medium.plasma() && !definition.hasFlag("PLASMA_PROOF")) return false;
        return !medium.magic() || definition.hasFlag("MAGIC_PROOF");
    }

    public EnergyConductionResult transferEnergy(EnergyPacket packet, boolean simulate) {
        if (energyConductor == null) {
            throw new IllegalStateException("Not an energy conductor: " + definition.id());
        }
        return energyConductor.transfer(packet, simulate);
    }

    public void setRedstoneSignal(int signal) {
        if (definition.kind() != TransportKind.REDSTONE_WIRE || signal < 0 || signal > 15) {
            throw new IllegalArgumentException("Invalid redstone transport signal");
        }
        redstoneSignal = signal;
    }

    public int redstoneSignal() { return redstoneSignal; }
    public long usedUnitsThisTick() { return usedUnitsThisTick; }

    /**
     * Starts one server tick: clears the per-tick transport budget ({@link #usedUnitsThisTick()})
     * and, for energy conductors, the per-tick packet budget.
     *
     * <p><b>Caller contract.</b> The runtime never resets itself, so the host owning it must call
     * this exactly once per server tick, before any {@link #reserve} or
     * {@link #transferEnergy} for that tick. A host that skips it does not fail loudly:
     * {@code usedUnitsThisTick} and the conductor's packet counter only accumulate, so the
     * per-tick bounds silently stop holding and throughput degrades tick over tick. The production
     * host is {@code CatalogTransportBlockEntity.serverTick}
     * ({@code neoforge/.../transport/CatalogTransportBlockEntity.java:105}); the cross-tick restore
     * it owes is locked by {@code CatalogTransportTickBudgetResetTest}.
     */
    public void beginTick() {
        usedUnitsThisTick = 0;
        if (energyConductor != null) energyConductor.beginTick();
    }

    public static Optional<EnergyTypeId> energyFamily(TransportKind kind) {
        return switch (kind) {
            case ROTATIONAL_AXLE -> Optional.of(StarterEnergyTypes.KINETIC_ROTATION);
            case ELECTRIC_WIRE, ELECTRIC_CABLE -> Optional.of(StarterEnergyTypes.ELECTRICITY);
            case LASER_WIRE -> Optional.of(StarterEnergyTypes.LIGHT);
            default -> Optional.empty();
        };
    }
}
