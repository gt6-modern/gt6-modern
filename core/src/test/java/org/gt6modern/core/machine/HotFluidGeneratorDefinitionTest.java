// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class HotFluidGeneratorDefinitionTest {
    @Test void exactEightCatalogIdentitiesRatesAndEfficiencies() {
        var definitions=HotFluidGeneratorDefinition.all();assertEquals(8,definitions.size());
        long[] rates={16,128,128,256,64,512,512,1024};int[] ids={9103,9107,9108,9109,9153,9157,9158,9159};
        for(int i=0;i<ids.length;i++) {
            var d=HotFluidGeneratorDefinition.byLegacyId(ids[i]).orElseThrow();
            assertEquals(rates[i],d.rate());assertEquals(i==2||i==6?9000:10000,d.efficiency());
            assertEquals(rates[i]*10,d.inputCapacity());assertEquals(rates[i]*20,d.outputStartThreshold());
            assertEquals("gt6modern:machine/burning_box_generator/"+ids[i],d.id());
        }
        var matches=MachineCatalog.loadDefault().ofFamily(MachineFamily.BURNING_BOX_GENERATOR).stream().filter(e->HotFluidGeneratorDefinition.forEntry(e).isPresent()).toList();assertEquals(8,matches.size());
        assertTrue(HotFluidGeneratorDefinition.byLegacyId(9147).isEmpty());assertTrue(HotFluidGeneratorDefinition.forEntry(null).isEmpty());
    }
}
