// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.energy.KineticEnergyBuffer;
import org.gt6modern.core.persistence.SchemaMigrationPlan;
import org.gt6modern.neoforge.energy.KineticEnergyNbt;

/** Ordered platform migrations for the Crusher's semantic NBT envelope. */
final class CrusherStateMigrations {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String KINETIC_ENERGY = "kinetic_energy";
    private static final SchemaMigrationPlan<CompoundTag> PLAN =
        SchemaMigrationPlan.<CompoundTag>builder(
            CrusherBlockEntity.PERSISTENCE_SCHEMA_VERSION,
            CrusherStateMigrations::readVersion
        )
            .step(1, CrusherStateMigrations::addEmptyKineticBuffer)
            .step(2, CrusherStateMigrations::addCompletionGate)
            .build();

    private CrusherStateMigrations() {
    }

    static CompoundTag migrate(CompoundTag state) {
        return PLAN.migrate(state).copy();
    }

    private static int readVersion(CompoundTag state) {
        if (!state.contains(SCHEMA_VERSION, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing Crusher persistence schema version");
        }
        return state.getInt(SCHEMA_VERSION);
    }

    private static CompoundTag addEmptyKineticBuffer(CompoundTag source) {
        CompoundTag migrated = source.copy();
        KineticEnergyBuffer empty = new KineticEnergyBuffer(16, 32, 64, 64);
        migrated.put(KINETIC_ENERGY, KineticEnergyNbt.write(empty.snapshot()));
        migrated.putInt(SCHEMA_VERSION, 2);
        return migrated;
    }

    private static CompoundTag addCompletionGate(CompoundTag source) {
        CompoundTag migrated = source.copy();
        CompoundTag processing = migrated.getCompound("processing");
        boolean blocked = processing.contains("phase", Tag.TAG_STRING)
            && "OUTPUT_BLOCKED".equals(processing.getString("phase"));
        migrated.putBoolean("awaiting_pull", blocked);
        if (blocked) migrated.putString("last_ku_phase", "push");
        migrated.putInt(SCHEMA_VERSION, 3);
        return migrated;
    }
}
