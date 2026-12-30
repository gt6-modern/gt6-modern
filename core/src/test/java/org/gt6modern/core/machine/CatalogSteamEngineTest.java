// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CatalogSteamEngineTest {
    private static final int[] IDS = {1300,1301,1302,1312,1313,1309,1303,1310,1304,1311,1305,1306,1307,1308};
    private static final int[] Q = {8,10,12,12,14,12,8,8,16,32,48,56,64,64};
    private static final int[] EFF = {3000,4000,5000,5000,5000,5000,6400,6450,5000,6200,6300,5800,5800,6000};

    private static CatalogSteamEngine engine(int id, int output, int efficiency) {
        return new CatalogSteamEngine(new CatalogSteamEngine.Definition(id, output, efficiency));
    }

    @Test void all28ActualCatalogDefinitionsAndPaidSingleBatch() {
        var catalog = MachineCatalog.loadDefault();
        assertEquals(28, catalog.ofFamily(MachineFamily.STEAM_ENGINE).stream().filter(CatalogSteamEngine::supports).count());
        for(int i=0;i<IDS.length;i++) for(int strong=0;strong<=1;strong++) {
            int id=IDS[i]+50*strong, q=Q[i]*(strong==0?1:4);
            var def=CatalogSteamEngine.Definition.from(catalog.getByLegacyId(id).getFirst());
            assertEquals(id,def.legacyId());assertEquals(q,def.output());assertEquals(EFF[i],def.efficiencyBasisPoints());
            assertEquals(400L*q,def.steamCapacity());assertEquals(2000L*q,def.energyCapacity());
            var e=new CatalogSteamEngine(def);var before=e.snapshot();
            assertEquals(199,e.fillSteam(199,true));assertEquals(before,e.snapshot());
            assertEquals(199,e.fillSteam(199,false));var partial=e.tick(1,false);
            assertEquals(0,partial.batches());assertEquals(0,e.storedKu());assertEquals(199,e.steamMb());
            assertEquals(1,e.fillSteam(1,false));var paid=e.tick(2,false);
            assertEquals(1,paid.batches());assertEquals(200,paid.consumedSteam());
            assertEquals(EFF[i]/100,paid.producedKu());assertEquals(EFF[i]/100,e.storedKu());
            assertEquals(1,paid.condensateMb());assertEquals(0,paid.signedOfferKu());assertEquals(0,e.steamMb());
            var stable=e.snapshot();assertEquals(0,e.tick(3,false).producedKu());assertEquals(stable,e.snapshot());
        }
    }

    @Test void aggregateFloorAndCapacityWithSimulation() {
        var e=engine(1310,8,6450);
        assertEquals(3200,e.fillSteam(Long.MAX_VALUE,true));assertEquals(0,e.steamMb());
        assertEquals(400,e.fillSteam(400,false));var result=e.tick(1,false);
        assertEquals(129,result.producedKu(),"two complete batches floor together, not 64+64");
        assertEquals(2,result.condensateMb());assertEquals(0,e.steamMb());
        assertEquals(3200,e.fillSteam(Long.MAX_VALUE,false));assertEquals(0,e.fillSteam(1,false));
    }

    @Test void noFuelNoEmissionAndPaidPhaseSingleDebitEvenWithoutReceiver() {
        for(int[] row:new int[][]{{1300,8,3000},{1350,32,3000}}) {
            var e=engine(row[0],row[1],row[2]);
            for(int t=1;t<=20;t++){
                var r=e.tick(t,t%20==0);assertEquals(0,r.producedKu());assertEquals(0,r.signedOfferKu());assertEquals(0,e.storedKu());
            }
            boolean positive=false,negative=false;
            long produced=0,debited=0;
            for(int t=21;t<=500;t++){
                if(e.storedKu()<e.definition().energyCapacity()/2)
                    assertEquals(e.definition().steamCapacity(),e.fillSteam(e.definition().steamCapacity(),false));
                long before=e.storedKu();var r=e.tick(t,t%20==0);
                produced+=r.producedKu();debited+=Math.abs(r.signedOfferKu());
                assertEquals(before+r.producedKu()-Math.abs(r.signedOfferKu())-r.overflowKu()-r.stoppedDecayKu(),e.storedKu());
                if(r.signedOfferKu()>0)positive=true;
                if(r.signedOfferKu()<0)negative=true;
                // Alternating receipt does not refill a rejected or unconnected output.
                long after=e.storedKu();e.recordDelivery(t%2==0 && r.signedOfferKu()!=0);assertEquals(after,e.storedKu());
                if(positive&&negative)break;
            }
            assertTrue(positive&&negative);assertEquals(produced-debited,e.storedKu());
        }
    }

    @Test void sourceOverflowStateVentAndStoppedEnergyDecay() {
        var e=engine(1300,8,3000);long cap=e.definition().energyCapacity();
        e.restore(new CatalogSteamEngine.Snapshot(1,1300,201,cap-1,0,0,false,false,false));
        var first=e.tick(1,false);assertEquals(1,first.batches());assertEquals(cap-1,e.storedKu());
        assertEquals(31,e.snapshot().state());assertFalse(e.stopped());assertEquals(1,e.steamMb());
        assertEquals(201,e.fillSteam(201,false));var overflow=e.tick(2,false);
        assertTrue(e.stopped());assertEquals(2,overflow.ventedSteamMb());assertEquals(0,e.steamMb());
        assertEquals(cap/64,overflow.stoppedDecayKu());assertEquals(cap-1-cap/64,e.storedKu());
        assertEquals(0,e.fillSteam(200,true));assertEquals(0,e.fillSteam(200,false));
        var decay=e.tick(3,false);assertEquals(0,decay.signedOfferKu());assertEquals(cap/64,decay.stoppedDecayKu());
        e.setStopped(false);assertEquals(200,e.fillSteam(200,false));
    }

    @Test void typedRestoreRejectsForeignCorruptOrOvercapBeforeMutation() {
        var original=engine(1350,32,3000);original.fillSteam(299,false);original.tick(7,false);
        var saved=original.snapshot();var restored=engine(1350,32,3000);restored.restore(saved);assertEquals(saved,restored.snapshot());
        assertThrows(IllegalArgumentException.class,()->restored.restore(new CatalogSteamEngine.Snapshot(1,1300,0,1,0,0,false,false,false)));
        assertThrows(IllegalArgumentException.class,()->restored.restore(new CatalogSteamEngine.Snapshot(1,1350,12801,0,0,0,false,false,false)));
        assertThrows(IllegalArgumentException.class,()->restored.restore(new CatalogSteamEngine.Snapshot(1,1350,0,64000,0,0,false,false,false)));
        assertThrows(IllegalArgumentException.class,()->restored.restore(new CatalogSteamEngine.Snapshot(1,1350,0,1,32,0,false,false,false)));
        assertEquals(saved,restored.snapshot());
    }
}
