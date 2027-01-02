// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class B03ZpmDechargerPacketTest {
    private static final long RATED = 131_072;

    @Test void quantumUsesUnitCountAndElectricUsesRatedPacketSize() {
        var quantum = BatteryBoxBlockEntity.emittedPacket(StarterEnergyTypes.QUANTUM, RATED, 2);
        assertEquals(1, quantum.absoluteSize());
        assertEquals(2 * RATED, quantum.packetCount());
        assertEquals(2 * RATED, quantum.totalAbsoluteUnits());
        var electric = BatteryBoxBlockEntity.emittedPacket(StarterEnergyTypes.ELECTRICITY, RATED, 2);
        assertEquals(RATED, electric.absoluteSize());
        assertEquals(2, electric.packetCount());
        assertEquals(2 * RATED, electric.totalAbsoluteUnits());
    }
}
