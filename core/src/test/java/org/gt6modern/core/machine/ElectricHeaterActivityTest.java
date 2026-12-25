// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ElectricHeaterActivityTest {
    @Test void onlyFiveExactSourceHeaterIdentities(){
        for(int id=10000;id<=10006;id++)
            assertEquals(id>=10001&&id<=10005,ElectricHeaterActivity.supports(id,"MultiTileEntityHeaterElectric"));
        assertFalse(ElectricHeaterActivity.supports(10001,"MultiTileEntityHeaterFlux"));
        assertFalse(ElectricHeaterActivity.supports(10001,null));
        assertFalse(ElectricHeaterActivity.supports(11001,"MultiTileEntityHeaterElectric"));
    }

    @Test void sourceTrinaryShiftAndExactlySixtyFourInactiveChecks(){
        assertEquals(0,ElectricHeaterActivity.projected(0,false));
        long history=ElectricHeaterActivity.nextHistory(0,true);
        assertEquals(1,history);
        assertEquals(2,ElectricHeaterActivity.projected(history,false));
        for(int i=0;i<63;i++){
            history=ElectricHeaterActivity.nextHistory(history,false);
            assertEquals(2,ElectricHeaterActivity.projected(history,false));
        }
        assertEquals(Long.MIN_VALUE,history);
        assertEquals(0,ElectricHeaterActivity.nextHistory(history,false));
        for(int i=0;i<64;i++)history=ElectricHeaterActivity.nextHistory(history,true);
        assertEquals(-1L,history);
        assertEquals(1,ElectricHeaterActivity.projected(history,false));
        assertEquals(0,ElectricHeaterActivity.projected(history,true));
        assertEquals(1,ElectricHeaterActivity.projected(history,false));
    }

    @Test void sourceContactCapAndImmediateStopWithRetainedHistory(){
        long history=ElectricHeaterActivity.nextHistory(0,true);
        long[] outputs={16,64,256,1024,4096};
        float[] expected={1.6F,6.4F,10F,10F,10F};
        for(int i=0;i<outputs.length;i++){
            assertEquals(expected[i],ElectricHeaterActivity.contactDamage(history,false,outputs[i]),0.00001F);
            assertEquals(0F,ElectricHeaterActivity.contactDamage(history,true,outputs[i]));
            assertEquals(0F,ElectricHeaterActivity.contactDamage(0,false,outputs[i]));
        }
    }

    @Test void canEmitIncludesPaidWasteWithoutReceiverAndSourceOverload(){
        var logic=new EnergyConverterLogic(32,16,8,32,1,false,true);
        var cold=logic.convert(1,0,10);
        assertFalse(cold.canEmit());assertEquals(0,cold.storageEnergy());
        assertEquals(0,ElectricHeaterActivity.nextHistory(0,cold.canEmit()));
        var paid=logic.convert(32,0,10);
        assertTrue(paid.canEmit());assertEquals(16,paid.outputUnits());
        assertEquals(0,paid.storageEnergy()); // source waste irrespective of a receiver.
        assertEquals(1,ElectricHeaterActivity.nextHistory(0,paid.canEmit()));
        var overloaded=logic.convert(66,0,10);
        assertTrue(overloaded.overloaded());assertTrue(overloaded.canEmit());
        assertEquals(1,ElectricHeaterActivity.nextHistory(0,overloaded.canEmit()));
    }
}
