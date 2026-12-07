// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertEquals(3, wire.packetsThisTick());
        EnergyConductionResult second = wire.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 2), false
        );
        assertTrue(second.output().isPresent());
        assertEquals(5, wire.packetsThisTick());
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
        EnergyConductionResult overLimit = axle.transfer(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 65, 1), false
        );
        assertTrue(overLimit.output().isPresent(),
            "D142: over-limit packets conduct normally; overload never alters a segment");
        assertEquals(1, axle.packetsThisTick());
    }
}
