// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;
import java.util.Optional;

/** Whole-packet KU receiver with explicit packet window, capacity and phase. */
public final class KineticEnergyBuffer extends AbstractWholePacketEnergyBuffer {
    private KineticPhase lastPhase;

    public KineticEnergyBuffer(
        long minimumPacketSize,
        long recommendedPacketSize,
        long maximumPacketSize,
        long capacity
    ) {
        super(minimumPacketSize, recommendedPacketSize, maximumPacketSize, capacity,
            "Invalid kinetic receiver limits");
    }

    public long minimumPacketSize() { return minimumPacketSize; }
    public long recommendedPacketSize() { return recommendedPacketSize; }
    public long maximumPacketSize() { return maximumPacketSize; }
    public long capacity() { return capacityUnits(); }
    public Optional<KineticPhase> lastPhase() { return Optional.ofNullable(lastPhase); }

    /** Returns the number of whole packets accepted. */
    public long receive(EnergyPacket packet, boolean simulate) {
        Objects.requireNonNull(packet, "packet");
        if (!packet.energyType().equals(StarterEnergyTypes.KINETIC_PUSH)) {
            return 0;
        }
        long packetSize = packet.absoluteSize();
        if (packetSize < minimumPacketSize || packetSize > maximumPacketSize) {
            return 0;
        }
        long acceptedPackets = acceptWholePackets(packetSize, packet.packetCount(), simulate);
        if (!simulate && acceptedPackets > 0) {
            lastPhase = KineticPhase.fromSignedSize(packet.signedSize());
        }
        return acceptedPackets;
    }

    public boolean consumeExact(long requestedUnits, boolean simulate) {
        if (requestedUnits <= 0) {
            throw new IllegalArgumentException("Consumed KU must be positive");
        }
        if (!hasUnits(requestedUnits)) {
            return false;
        }
        if (!simulate) {
            removeUnits(requestedUnits);
        }
        return true;
    }

    public KineticEnergySnapshot snapshot() {
        return new KineticEnergySnapshot(
            KineticEnergySnapshot.CURRENT_SCHEMA_VERSION,
            StarterEnergyTypes.KINETIC_PUSH,
            storedUnits(),
            Optional.ofNullable(lastPhase)
        );
    }

    public void restore(KineticEnergySnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != KineticEnergySnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported kinetic energy schema: " + snapshot.schemaVersion()
            );
        }
        if (!snapshot.energyType().equals(StarterEnergyTypes.KINETIC_PUSH)) {
            throw new IllegalArgumentException(
                "Unsupported energy family for KU buffer: " + snapshot.energyType()
            );
        }
        if (snapshot.storedUnits() > capacityUnits()) {
            throw new IllegalArgumentException(
                "Saved KU exceeds receiver capacity: " + snapshot.storedUnits()
            );
        }
        storedUnits = snapshot.storedUnits();
        lastPhase = snapshot.lastPhase().orElse(null);
    }
}
