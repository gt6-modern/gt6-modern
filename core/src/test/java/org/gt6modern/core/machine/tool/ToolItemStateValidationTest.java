// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class ToolItemStateValidationTest {
    private static final MaterialId STEEL = MaterialId.gt6Modern("steel");

    @Test void unsupportedVersionCannotEnterActionState() {
        assertThrows(IllegalArgumentException.class, () ->
            new ToolItemState(2, STEEL, STEEL, 100, 0, 0, 0, 0, "default"));
    }
    @Test void negativeWearCannotRestoreExtraDurability() {
        assertThrows(IllegalArgumentException.class, () ->
            new ToolItemState(1, STEEL, STEEL, 100, -1, 0, 0, 0, "default"));
    }
    @Test void overCapacityChargeCannotRestoreUnownedEnergy() {
        assertThrows(IllegalArgumentException.class, () ->
            new ToolItemState(1, STEEL, STEEL, 100, 0, 1001, 1000, 32, "default"));
    }
}
