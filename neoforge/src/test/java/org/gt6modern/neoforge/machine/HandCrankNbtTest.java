// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class HandCrankNbtTest {
    @Test
    void roundTripsOnlyTheActiveLatchWithVersionedSchema() {
        assertTrue(HandCrankNbt.read(HandCrankNbt.write(true)));
        assertFalse(HandCrankNbt.read(HandCrankNbt.write(false)));
    }

    @Test
    void rejectsMissingWrongVersionAndWronglyTypedPayloads() {
        assertThrows(IllegalArgumentException.class, () -> HandCrankNbt.read(new CompoundTag()));
        CompoundTag wrongVersion = HandCrankNbt.write(true);
        wrongVersion.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> HandCrankNbt.read(wrongVersion));
        CompoundTag wrongType = HandCrankNbt.write(true);
        wrongType.putString("active", "true");
        assertThrows(IllegalArgumentException.class, () -> HandCrankNbt.read(wrongType));
    }
}
