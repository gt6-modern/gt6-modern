// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class PacketEnergyNbtTest {
    @Test
    void roundTripsFamilyUnitsAndSignWithStrictSchema() {
        PacketEnergySnapshot snapshot = new PacketEnergySnapshot(
            PacketEnergySnapshot.CURRENT_SCHEMA_VERSION,
            StarterEnergyTypes.ELECTRICITY,
            4_096,
            -1
        );
        assertEquals(snapshot, PacketEnergyNbt.read(PacketEnergyNbt.write(snapshot)));

        CompoundTag incomplete = PacketEnergyNbt.write(snapshot);
        incomplete.remove("last_sign");
        assertThrows(IllegalArgumentException.class, () -> PacketEnergyNbt.read(incomplete));
    }
}
