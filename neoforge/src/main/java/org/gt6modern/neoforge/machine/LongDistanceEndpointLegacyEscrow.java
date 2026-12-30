// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Identity-bound inert old-world data for Long Distance endpoints only.
 * This value is not an energy buffer, an energy handler or a payout.
 */
record LongDistanceEndpointLegacyEscrow(String machineId,long magnitude,String origin) {
    static final String KEY="long_distance_legacy_escrow";
    private static final int VERSION=1;
    private static final String VERSION_KEY="schema_version";
    private static final String ID_KEY="machine_id";
    private static final String MAGNITUDE_KEY="magnitude";
    private static final String ORIGIN_KEY="origin";
    private static final Set<String> FIELDS=Set.of(VERSION_KEY,ID_KEY,MAGNITUDE_KEY,ORIGIN_KEY);
    private static final Set<String> IDS=Set.of(
        "gt6modern:machine/energy_converter/10064","gt6modern:machine/energy_converter/10065",
        "gt6modern:machine/energy_converter/10066","gt6modern:machine/energy_converter/10067",
        "gt6modern:machine/energy_converter/10068");
    private static final Set<String> ORIGINS=Set.of("none","converter_v1","converter_v0","generic_machine");

    LongDistanceEndpointLegacyEscrow {
        if(machineId==null||!IDS.contains(machineId)||magnitude<0||origin==null||!ORIGINS.contains(origin)
            ||(magnitude==0)!=origin.equals("none")) {
            throw new IllegalArgumentException("invalid inert Long Distance endpoint escrow");
        }
    }

    static LongDistanceEndpointLegacyEscrow empty(String machineId) {
        return new LongDistanceEndpointLegacyEscrow(machineId,0,"none");
    }

    /** Caller has validated the existing typed generic machine payload and its identity/family. */
    static LongDistanceEndpointLegacyEscrow fromValidatedGeneric(String machineId,long rawMagnitude) {
        return fromOld(machineId,rawMagnitude,"generic_machine");
    }

    private static LongDistanceEndpointLegacyEscrow fromOld(String machineId,long rawMagnitude,String provenance) {
        return rawMagnitude==0?empty(machineId):new LongDistanceEndpointLegacyEscrow(machineId,rawMagnitude,provenance);
    }

    /**
     * Read the old identity-bound v1 converter payload, previous versionless v0
     * layout, or the new identity-bound nested escrow. The reader never mutates
     * the source tag; a new nested escrow and an old nonzero active balance are
     * mutually exclusive. An imported raw magnitude is data, not spendable EU.
     */
    static Optional<LongDistanceEndpointLegacyEscrow> fromConverter(CompoundTag raw,String machineId) {
        if(machineId==null||!IDS.contains(machineId)||!validCommonFields(raw))return Optional.empty();
        boolean bound=raw.contains(VERSION_KEY);
        if(bound) {
            if(!raw.contains(VERSION_KEY,Tag.TAG_INT)||raw.getInt(VERSION_KEY)!=VERSION
                ||!raw.contains(ID_KEY,Tag.TAG_STRING)||!machineId.equals(raw.getString(ID_KEY)))return Optional.empty();
        } else if(raw.contains(ID_KEY)&&(!raw.contains(ID_KEY,Tag.TAG_STRING)
            ||!machineId.equals(raw.getString(ID_KEY))))return Optional.empty();
        long oldMagnitude=raw.getLong("storage");
        if(!raw.contains(KEY))return Optional.of(fromOld(machineId,oldMagnitude,bound?"converter_v1":"converter_v0"));
        if(!bound||oldMagnitude!=0||!raw.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();
        var escrow=raw.getCompound(KEY);
        if(!escrow.getAllKeys().equals(FIELDS)||!escrow.contains(VERSION_KEY,Tag.TAG_INT)
            ||escrow.getInt(VERSION_KEY)!=VERSION||!escrow.contains(ID_KEY,Tag.TAG_STRING)
            ||!machineId.equals(escrow.getString(ID_KEY))||!escrow.contains(MAGNITUDE_KEY,Tag.TAG_LONG)
            ||!escrow.contains(ORIGIN_KEY,Tag.TAG_STRING))return Optional.empty();
        try {
            return Optional.of(new LongDistanceEndpointLegacyEscrow(machineId,
                escrow.getLong(MAGNITUDE_KEY),escrow.getString(ORIGIN_KEY)));
        } catch(IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static boolean validCommonFields(CompoundTag raw) {
        if(raw==null||!raw.contains("storage",Tag.TAG_LONG)||raw.getLong("storage")<0
            ||!raw.contains("mode",Tag.TAG_INT)||raw.getInt("mode")<0||raw.getInt("mode")>15
            ||!raw.contains("stopped",Tag.TAG_BYTE)||!raw.contains("overload_strikes",Tag.TAG_INT)
            ||raw.getInt("overload_strikes")<0||!raw.contains("total_emitted",Tag.TAG_LONG)
            ||raw.getLong("total_emitted")<0)return false;
        byte stopped=raw.getByte("stopped");
        return stopped==0||stopped==1;
    }

    CompoundTag save() {
        var tag=new CompoundTag();
        tag.putInt(VERSION_KEY,VERSION);
        tag.putString(ID_KEY,machineId);
        tag.putLong(MAGNITUDE_KEY,magnitude);
        tag.putString(ORIGIN_KEY,origin);
        return tag;
    }
}
