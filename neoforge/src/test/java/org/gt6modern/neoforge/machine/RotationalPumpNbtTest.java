// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.machine.RotationalPumpSnapshot;
import org.gt6modern.core.machine.RotationalPumpTier;
import org.junit.jupiter.api.Test;

class RotationalPumpNbtTest {
    @Test
    void roundTripsPauseActivityTierEnergyAndRescan() {
        RotationalPumpSnapshot snapshot = new RotationalPumpSnapshot(1, RotationalPumpTier.HUGE, 8192, true, false, 3007);
        assertEquals(snapshot, RotationalPumpNbt.read(RotationalPumpNbt.write(snapshot)));
    }

    @Test
    void rejectsIncompleteOrForgedTierPayload() {
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpNbt.read(new CompoundTag()));
        CompoundTag tag = RotationalPumpNbt.write(new RotationalPumpSnapshot(1, RotationalPumpTier.SMALL, 0, false, false, 0));
        tag.putInt("tier_legacy_id", 99999);
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpNbt.read(tag));
    }
}
