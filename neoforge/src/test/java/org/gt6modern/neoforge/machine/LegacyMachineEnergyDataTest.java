// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyMachineEnergyDataTest {
    private static final String MACHINE_ID = "gt6modern:battery_box";
    private static final EnergyTypeId TYPE = StarterEnergyTypes.ELECTRICITY;
    private static final EnergyTypeId OTHER_TYPE = StarterEnergyTypes.KINETIC_ROTATION;
    private static final long CAPACITY = 100_000L;

    private static CompoundTag root(int schema, String machineId) {
        CompoundTag tag = new CompoundTag();
        CompoundTag machine = new CompoundTag();
        machine.putInt("schema_version", schema);
        machine.putString("machine_id", machineId);
        tag.put(LegacyMachineEnergyData.ROOT, machine);
        return tag;
    }

    private static void withEnergy(CompoundTag tag, EnergyTypeId type, long storedUnits) {
        CompoundTag machine = tag.getCompound(LegacyMachineEnergyData.ROOT);
        machine.put("energy", PacketEnergyNbt.write(new PacketEnergySnapshot(1, type, storedUnits, 1)));
    }

    @Test
    void validSameFamilySchema1ClampsToCapacity() {
        CompoundTag tag = root(1, MACHINE_ID);
        withEnergy(tag, TYPE, CAPACITY * 2);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.present());
        assertTrue(data.valid());
        assertEquals(CAPACITY, data.energy());
        assertNotNull(data.machine());
    }

    @Test
    void validSameFamilySchema2BelowCapacityUnchanged() {
        CompoundTag tag = root(2, MACHINE_ID);
        withEnergy(tag, TYPE, 4096L);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.valid());
        assertEquals(4096L, data.energy());
        assertNotNull(data.machine());
    }

    @Test
    void wrongFamilyKeepsValidatedMachineButNotValid() {
        CompoundTag tag = root(1, MACHINE_ID);
        withEnergy(tag, OTHER_TYPE, 4096L);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.present());
        assertFalse(data.valid());
        assertEquals(0L, data.energy());
        assertNotNull(data.machine());
    }

    @Test
    void wrongIdentityYieldsNullMachine() {
        CompoundTag tag = root(1, "gt6modern:other_machine");
        withEnergy(tag, TYPE, 4096L);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.present());
        assertFalse(data.valid());
        assertNull(data.machine());
    }

    @Test
    void wrongSchemaYieldsNullMachine() {
        CompoundTag tag = root(3, MACHINE_ID);
        withEnergy(tag, TYPE, 4096L);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.present());
        assertFalse(data.valid());
        assertNull(data.machine());
    }

    @Test
    void malformedNestedEnergyPreservesValidMachineAndNoCharge() {
        CompoundTag tag = root(1, MACHINE_ID);
        CompoundTag machine = tag.getCompound(LegacyMachineEnergyData.ROOT);
        machine.putInt("energy", 5);

        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(tag, MACHINE_ID, TYPE, CAPACITY);

        assertTrue(data.present());
        assertFalse(data.valid());
        assertEquals(0L, data.energy());
        assertNotNull(data.machine());
    }

    @Test
    void absentRootIsNeitherPresentNorValid() {
        LegacyMachineEnergyData data = LegacyMachineEnergyData.parse(
            new CompoundTag(), MACHINE_ID, TYPE, CAPACITY);

        assertFalse(data.present());
        assertFalse(data.valid());
        assertNull(data.machine());
    }
}
