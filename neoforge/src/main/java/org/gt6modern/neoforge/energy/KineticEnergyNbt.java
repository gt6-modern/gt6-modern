// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.KineticEnergySnapshot;
import org.gt6modern.core.energy.KineticPhase;

/** Strict namespaced schema-v1 persistence for a KU receiver. */
public final class KineticEnergyNbt {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String ENERGY_TYPE = "energy_type";
    private static final String STORED_UNITS = "stored_units";
    private static final String LAST_PHASE = "last_phase";

    private KineticEnergyNbt() {
    }

    public static CompoundTag write(KineticEnergySnapshot snapshot) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        tag.putString(ENERGY_TYPE, snapshot.energyType().toString());
        tag.putLong(STORED_UNITS, snapshot.storedUnits());
        snapshot.lastPhase().ifPresent(phase -> tag.putString(
            LAST_PHASE,
            phase.persistentName()
        ));
        return tag;
    }

    public static KineticEnergySnapshot read(CompoundTag tag) {
        require(tag, SCHEMA_VERSION, Tag.TAG_INT);
        require(tag, ENERGY_TYPE, Tag.TAG_STRING);
        require(tag, STORED_UNITS, Tag.TAG_LONG);
        Optional<KineticPhase> phase = tag.contains(LAST_PHASE, Tag.TAG_STRING)
            ? Optional.of(KineticPhase.parse(tag.getString(LAST_PHASE)))
            : Optional.empty();
        return new KineticEnergySnapshot(
            tag.getInt(SCHEMA_VERSION),
            EnergyTypeId.parse(tag.getString(ENERGY_TYPE)),
            tag.getLong(STORED_UNITS),
            phase
        );
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) {
            throw new IllegalArgumentException("Missing kinetic energy field: " + key);
        }
    }
}
