// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergySnapshot;

/** Strict schema-v1 persistence for any native GT packet receiver. */
public final class PacketEnergyNbt {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String ENERGY_TYPE = "energy_type";
    private static final String STORED_UNITS = "stored_units";
    private static final String LAST_SIGN = "last_sign";

    private PacketEnergyNbt() {
    }

    public static CompoundTag write(PacketEnergySnapshot snapshot) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        tag.putString(ENERGY_TYPE, snapshot.energyType().toString());
        tag.putLong(STORED_UNITS, snapshot.storedUnits());
        tag.putInt(LAST_SIGN, snapshot.lastSign());
        return tag;
    }

    public static PacketEnergySnapshot read(CompoundTag tag) {
        require(tag, SCHEMA_VERSION, Tag.TAG_INT);
        require(tag, ENERGY_TYPE, Tag.TAG_STRING);
        require(tag, STORED_UNITS, Tag.TAG_LONG);
        require(tag, LAST_SIGN, Tag.TAG_INT);
        return new PacketEnergySnapshot(
            tag.getInt(SCHEMA_VERSION), EnergyTypeId.parse(tag.getString(ENERGY_TYPE)),
            tag.getLong(STORED_UNITS), tag.getInt(LAST_SIGN)
        );
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) {
            throw new IllegalArgumentException("Missing packet energy field: " + key);
        }
    }
}
