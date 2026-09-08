// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class ToolItemStateTest {
    private static final MaterialId STEEL = MaterialId.gt6Modern("steel");
    private static final MaterialId WOOD = MaterialId.gt6Modern("wood");

    @Test void handToolDamageUsesLongUnitsWithoutVanillaDamageTruncation() {
        var original = new ToolItemState(1, STEEL, WOOD, 10_000_000_000L, 5_000_000_000L, 0, 0, 0, "default");
        var used = original.use(10_000, true).orElseThrow();
        assertEquals(5_000_010_000L, used.damage());
        assertEquals(5_000_000_000L, original.damage());
    }

    @Test void insufficientElectricEnergyCannotSpendPhysicalDurability() {
        var original = new ToolItemState(1, STEEL, STEEL, 100_000, 400, 99, 100_000, 32, "default");
        assertTrue(original.use(100, true).isEmpty());
        assertEquals(400, original.damage());
        assertEquals(99, original.storedEnergy());
    }

    @Test void electricMissedWearRollStillConsumesExactEnergy() {
        var original = new ToolItemState(1, STEEL, STEEL, 100_000, 400, 1_000, 100_000, 32, "default");
        var used = original.use(200, false).orElseThrow();
        assertEquals(400, used.damage());
        assertEquals(800, used.storedEnergy());
    }
}
