// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;

/**
 * Read-only validator/reader for the old generic machine save payload
 * ({@code gt6modern_machine} root compound). It never mutates the input tag;
 * the validated machine compound (if any) is handed to the caller for cover
 * preservation via {@code loadLegacyCovers}. Any malformed, unsupported or
 * foreign-typed payload yields {@link #valid()} {@code false} and no energy;
 * a valid payload of the correct energy type is the only one that transfers.
 */
final class LegacyMachineEnergyData {
    static final String ROOT = "gt6modern_machine";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String MACHINE_ID = "machine_id";

    private final boolean present;
    private final boolean valid;
    private final long energy;
    private final CompoundTag machine;

    private LegacyMachineEnergyData(boolean present, boolean valid, long energy, CompoundTag machine) {
        this.present = present;
        this.valid = valid;
        this.energy = energy;
        this.machine = machine;
    }

    /** Whether an old payload node existed at all (for a warn on rejection). */
    boolean present() {
        return present;
    }

    /** Whether the payload validated and energy may be adopted. */
    boolean valid() {
        return valid;
    }

    /** Clamped transferable energy in the expected type, valid only when {@link #valid()}. */
    long energy() {
        return energy;
    }

    /** Validated machine compound for cover preservation, or null. */
    CompoundTag machine() {
        return machine;
    }

    /**
     * Validate the root payload and read the nested packet energy. Only the
     * expected energy type transfers; a mismatched type still yields a
     * validated machine so cover identity may be preserved without minting
     * energy. Never mutates {@code tag}.
     */
    static LegacyMachineEnergyData parse(CompoundTag tag, String expectedMachineId,
                                         EnergyTypeId expectedType, long capacity) {
        if (!tag.contains(ROOT)) {
            return new LegacyMachineEnergyData(false, false, 0, null);
        }
        if (!tag.contains(ROOT, Tag.TAG_COMPOUND)) {
            return new LegacyMachineEnergyData(true, false, 0, null);
        }
        CompoundTag root = tag.getCompound(ROOT);
        if (!root.contains(SCHEMA_VERSION, Tag.TAG_INT)) {
            return new LegacyMachineEnergyData(true, false, 0, null);
        }
        int schema = root.getInt(SCHEMA_VERSION);
        if (schema != 1 && schema != 2) {
            return new LegacyMachineEnergyData(true, false, 0, null);
        }
        if (!root.contains(MACHINE_ID, Tag.TAG_STRING)
            || !expectedMachineId.equals(root.getString(MACHINE_ID))) {
            return new LegacyMachineEnergyData(true, false, 0, null);
        }
        // Machine identity validated: preserve cover identity even if energy
        // does not transfer (type mismatch / malformed energy).
        if (!root.contains("energy", Tag.TAG_COMPOUND)) {
            return new LegacyMachineEnergyData(true, false, 0, root);
        }
        PacketEnergySnapshot snapshot;
        try {
            snapshot = PacketEnergyNbt.read(root.getCompound("energy"));
        } catch (RuntimeException ex) {
            return new LegacyMachineEnergyData(true, false, 0, root);
        }
        if (snapshot.schemaVersion() != 1 || !snapshot.energyType().equals(expectedType)) {
            // Foreign or unsupported energy type: no energy transfers, but the
            // validated machine survives for cover preservation.
            return new LegacyMachineEnergyData(true, false, 0, root);
        }
        long stored = snapshot.storedUnits();
        if (stored < 0) {
            return new LegacyMachineEnergyData(true, false, 0, root);
        }
        return new LegacyMachineEnergyData(true, true, Math.min(stored, capacity), root);
    }
}
