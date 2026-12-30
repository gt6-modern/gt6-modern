// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pure schema controls; actual paid old-world inputs are verified separately on a dedicated server. */
class LongDistanceEndpointLegacyEscrowTest {
    private static final String ID="gt6modern:machine/energy_converter/10064";
    private static final String FOREIGN="gt6modern:machine/energy_converter/10065";

    @Test
    void preservesEveryNonnegativeOldRawMagnitudeAsInertIdentityBoundDataWithoutClamp() {
        for(long raw:new long[]{0,2048,8191,Long.MAX_VALUE}) {
            var input=old(ID,raw);
            var before=input.copy();
            var value=LongDistanceEndpointLegacyEscrow.fromConverter(input,ID).orElseThrow();
            assertEquals(raw,value.magnitude());
            assertEquals(ID,value.machineId());
            assertEquals(raw==0?"none":"converter_v1",value.origin());
            assertEquals(before,input,"only read original source payload");
            var save=save(value);
            assertEquals(0,save.getLong("storage"),"active state always zero");
            var decoded=LongDistanceEndpointLegacyEscrow.fromConverter(save,ID).orElseThrow();
            assertEquals(value,decoded);
            assertEquals(value,LongDistanceEndpointLegacyEscrow.fromConverter(save(decoded),ID).orElseThrow(),
                "new payload reads idempotently: never add old storage a second time");
        }
    }

    @Test
    void freshAndUnversionedOldPayloadsHaveExplicitDistinctProvenance() {
        var fresh=LongDistanceEndpointLegacyEscrow.empty(ID);
        assertEquals(0,fresh.magnitude());
        assertEquals("none",fresh.origin());
        assertEquals(fresh,LongDistanceEndpointLegacyEscrow.fromConverter(save(fresh),ID).orElseThrow());
        var unversioned=old(ID,8191);
        unversioned.remove("schema_version");unversioned.remove("machine_id");
        var legacy=LongDistanceEndpointLegacyEscrow.fromConverter(unversioned,ID).orElseThrow();
        assertEquals(8191,legacy.magnitude());
        assertEquals("converter_v0",legacy.origin());
        assertEquals(ID,legacy.machineId());
        assertEquals(legacy,LongDistanceEndpointLegacyEscrow.fromConverter(save(legacy),ID).orElseThrow());
        var unversionedForeign=unversioned.copy();
        unversionedForeign.putString("machine_id",FOREIGN);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(unversionedForeign,ID).isEmpty());
    }

    @Test
    void validatedOldGenericMagnitudeRemainsInertAndDoesNotBecomeActiveStorage() {
        // The caller must first validate old generic machine identity/type/schema;
        // this helper only accepts the passed nonnegative raw magnitude.
        var legacy=LongDistanceEndpointLegacyEscrow.fromValidatedGeneric(ID,9000);
        assertEquals(9000,legacy.magnitude());
        assertEquals("generic_machine",legacy.origin());
        assertEquals(ID,legacy.machineId());
        assertEquals(legacy,LongDistanceEndpointLegacyEscrow.fromConverter(save(legacy),ID).orElseThrow());
        assertThrows(IllegalArgumentException.class,()->LongDistanceEndpointLegacyEscrow.fromValidatedGeneric(ID,-1));
        assertEquals("none",LongDistanceEndpointLegacyEscrow.fromValidatedGeneric(ID,0).origin());
    }

    @Test
    void rejectsForeignMalformedUnknownAndDoubleBalanceBeforeAnyMigration() {
        var value=LongDistanceEndpointLegacyEscrow.fromConverter(old(ID,2048),ID).orElseThrow();
        var valid=save(value);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(valid,FOREIGN).isEmpty(),"foreign host");
        var wrongOld=old(FOREIGN,2048);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(wrongOld,ID).isEmpty());
        var wrongType=old(ID,2048);wrongType.putInt("storage",2048);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(wrongType,ID).isEmpty());
        var negative=old(ID,-1);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(negative,ID).isEmpty());
        var wrongVersion=old(ID,2048);wrongVersion.putInt("schema_version",99);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(wrongVersion,ID).isEmpty());
        var nonzeroActive=valid.copy();nonzeroActive.putLong("storage",1);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(nonzeroActive,ID).isEmpty(),"never combine balances");
        var foreignEscrow=valid.copy();foreignEscrow.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putString("machine_id",FOREIGN);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(foreignEscrow,ID).isEmpty());
        var badEscrowVersion=valid.copy();badEscrowVersion.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putInt("schema_version",2);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(badEscrowVersion,ID).isEmpty());
        var malformed=valid.copy();malformed.putString(LongDistanceEndpointLegacyEscrow.KEY,"not a compound");
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(malformed,ID).isEmpty());
        var badMagnitude=valid.copy();badMagnitude.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putInt("magnitude",2048);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(badMagnitude,ID).isEmpty());
        var negativeMagnitude=valid.copy();negativeMagnitude.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putLong("magnitude",-1);
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(negativeMagnitude,ID).isEmpty());
        var badOrigin=valid.copy();badOrigin.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putString("origin","imaginary_refund");
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(badOrigin,ID).isEmpty());
        var inconsistent=valid.copy();inconsistent.getCompound(LongDistanceEndpointLegacyEscrow.KEY).putString("origin","none");
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(inconsistent,ID).isEmpty());
        var unbound=valid.copy();unbound.remove("schema_version");unbound.remove("machine_id");
        assertTrue(LongDistanceEndpointLegacyEscrow.fromConverter(unbound,ID).isEmpty(),"new escrow must be identity-bound to current envelope");
        assertEquals(2048,value.magnitude(),"rejected inputs do not mutate previously committed value");
        assertEquals(valid,save(value),"prior valid escrow remains exactly representable");
    }

    private static CompoundTag old(String id,long stored) {
        var tag=new CompoundTag();
        tag.putInt("schema_version",1);
        tag.putString("machine_id",id);
        tag.putLong("storage",stored);
        tag.putInt("mode",0);
        tag.putBoolean("stopped",false);
        tag.putInt("overload_strikes",0);
        tag.putLong("total_emitted",0);
        return tag;
    }
    private static CompoundTag save(LongDistanceEndpointLegacyEscrow value) {
        var tag=old(value.machineId(),0);
        tag.put(LongDistanceEndpointLegacyEscrow.KEY,value.save());
        var nested=tag.getCompound(LongDistanceEndpointLegacyEscrow.KEY);
        assertTrue(nested.contains("schema_version",Tag.TAG_INT)&&nested.getInt("schema_version")==1);
        assertTrue(nested.contains("machine_id",Tag.TAG_STRING)&&nested.getString("machine_id").equals(value.machineId()));
        assertTrue(nested.contains("magnitude",Tag.TAG_LONG)&&nested.getLong("magnitude")==value.magnitude());
        assertTrue(nested.contains("origin",Tag.TAG_STRING)&&nested.getString("origin").equals(value.origin()));
        return tag;
    }
}
