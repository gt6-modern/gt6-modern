// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fuel.FuelMapId;
import org.junit.jupiter.api.Test;

class LiquidMotorDefinitionTest {
    @Test void eightPinnedDefinitionsMatchTheExistingCatalog() {
        int[] ids={9147,9146,9145,9148,9149,9197,9198,9199};
        long[] rates={16,16,24,32,64,128,256,512};
        String[] materials={"bronze","arsenic_copper","arsenic_bronze","steel","invar","titanium","tungstensteel","iridium"};
        assertEquals(8,LiquidMotorDefinition.all().size());
        for(int i=0;i<ids.length;i++){
            var d=LiquidMotorDefinition.byLegacyId(ids[i]).orElseThrow();
            assertEquals("gt6modern:machine/energy_converter/"+ids[i],d.id());
            assertEquals("gt6modern:"+materials[i],d.materialId());
            assertEquals(rates[i],d.rate());assertEquals(rates[i]*10,d.tankCapacity());
            assertEquals(10000,d.efficiency());assertEquals(FuelMapId.ENGINE,d.fuelMap());
            var entry=MachineCatalog.loadDefault().getByLegacyId(ids[i]).getFirst();
            assertEquals(d,LiquidMotorDefinition.forEntry(entry).orElseThrow());
            assertEquals(Long.toString(d.rate()),entry.output());assertEquals(d.efficiency(),entry.efficiency());
            assertEquals(d.materialId(),entry.materialId());assertEquals("Engine",entry.fuelmap());
        }
    }
    @Test void invalidDefinitionParametersAreRejected(){
        var d=LiquidMotorDefinition.all().getFirst();
        assertThrows(IllegalArgumentException.class,()->new LiquidMotorDefinition(d.legacyId(),"gt6modern:wrong",d.materialId(),16,10000));
        assertThrows(IllegalArgumentException.class,()->new LiquidMotorDefinition(d.legacyId(),d.id(),d.materialId(),0,10000));
        assertThrows(IllegalArgumentException.class,()->new LiquidMotorDefinition(d.legacyId(),d.id(),d.materialId(),16,10001));
        assertThrows(IllegalArgumentException.class,()->new LiquidMotorDefinition(d.legacyId(),d.id(),d.materialId(),16,-1));
    }
    @Test void unrelatedCatalogEntriesAreNotLiquidMotors() {
        assertTrue(LiquidMotorDefinition.forEntry(null).isEmpty());
        assertTrue(LiquidMotorDefinition.byLegacyId(1304).isEmpty());
        var all=MachineCatalog.loadDefault();
        assertEquals(8,all.ofFamily(MachineFamily.ENERGY_CONVERTER).stream().filter(e->LiquidMotorDefinition.forEntry(e).isPresent()).count());
        assertTrue(LiquidMotorDefinition.forEntry(all.getByLegacyId(20161).getFirst()).isEmpty());
        assertThrows(UnsupportedOperationException.class,()->LiquidMotorDefinition.all().clear());
    }
}
