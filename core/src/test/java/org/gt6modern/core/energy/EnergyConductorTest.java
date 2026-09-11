// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnergyConductorTest {
    @Test
    void electricSegmentPreservesSignSubtractsLossAndTracksAmperage() {
        EnergyConductor wire = new EnergyConductor(
            StarterEnergyTypes.ELECTRICITY, 128, 4, 2
        );
        EnergyConductionResult simulation = wire.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, -32, 3), true
        );
        assertEquals(-30, simulation.output().orElseThrow().signedSize());
        assertEquals(0, wire.packetsThisTick());

        EnergyConductionResult first = wire.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, -32, 3), false
        );
        assertEquals(-30, first.output().orElseThrow().signedSize());
        assertEquals(3, wire.packetsThisTick());
        wire.beginTick();
        assertEquals(0, wire.packetsThisTick());
    }

    @Test
    void rejectsWrongFamilyAndPacketsLostEntirelyInSegment() {
        EnergyConductor axle = new EnergyConductor(
            StarterEnergyTypes.KINETIC_ROTATION, 64, 8, 0
        );
        assertTrue(axle.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false
        ).output().isEmpty());
        EnergyConductor lossy = new EnergyConductor(
            StarterEnergyTypes.ELECTRICITY, 64, 8, 4
        );
        assertTrue(lossy.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 4, 1), false
        ).output().isEmpty());
    }

    /**
     * Legacy GT6 segments never degrade or stop an over-limit packet at the
     * conduction level (MultiTileEntityWireElectric.transferElectricity only
     * applies per-segment loss); overload is a wire burn-counter concern, so
     * the conductor result carries no overload flag (D142).
     */
    @Test
    void overLimitPacketsStillConductWithSegmentLossOnly() {
        EnergyConductor axle = new EnergyConductor(
            StarterEnergyTypes.KINETIC_ROTATION, 64, 8, 0
        );
        EnergyConductionResult oversized = axle.transfer(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 65, 1), false
        );
        assertEquals(65, oversized.output().orElseThrow().absoluteSize());

        EnergyConductor wire = new EnergyConductor(
            StarterEnergyTypes.ELECTRICITY, 128, 4, 2
        );
        wire.beginTick();
        assertEquals(3, wire.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, -32, 3), false
        ).packetsThisTick());
        // Beyond the per-tick packet bandwidth the packet still conducts.
        EnergyConductionResult beyond = wire.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 2), false
        );
        assertEquals(30, beyond.output().orElseThrow().absoluteSize());
        assertEquals(5, beyond.packetsThisTick());
    }
}
