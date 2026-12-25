// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ElectricEngineLogicTest {
    @Test void allFiveSourceRatedPulsesAndDoubleChargePayOneThreshold() {
        for(long input:new long[]{32,128,512,2048,8192}) {
            long output=input/2;
            var once=ElectricEngineLogic.tick(ElectricEngineLogic.initial(),input,input,output,1);
            assertEquals(output,once.signedOutput());assertEquals(0,once.remainingEnergy());assertTrue(once.state().active());
            var doubleFirst=ElectricEngineLogic.tick(ElectricEngineLogic.initial(),2*input,input,output,1);
            assertEquals(output,doubleFirst.signedOutput());assertEquals(input,doubleFirst.remainingEnergy());
            var second=ElectricEngineLogic.tick(doubleFirst.state(),doubleFirst.remainingEnergy(),input,output,2);
            assertEquals(output,second.signedOutput());assertEquals(0,second.remainingEnergy());
            // The source owns one threshold debit independently of later receiver acceptance.
            var noReceiver=ElectricEngineLogic.tick(second.state(),0,input,output,3);
            assertEquals(0,noReceiver.signedOutput());assertEquals(0,noReceiver.remainingEnergy());assertFalse(noReceiver.state().active());
        }
    }

    @Test void halfChargeRemainsWithoutFreePulseUntilActualThreshold() {
        var first=ElectricEngineLogic.tick(ElectricEngineLogic.initial(),16,32,16,1);
        assertEquals(16,first.remainingEnergy());assertEquals(0,first.signedOutput());assertFalse(first.state().active());
        var wait=ElectricEngineLogic.tick(first.state(),16,32,16,2);
        assertEquals(16,wait.remainingEnergy());assertEquals(0,wait.signedOutput());
        var second=ElectricEngineLogic.tick(wait.state(),wait.remainingEnergy()+16,32,16,3);
        assertEquals(16,second.signedOutput());assertEquals(0,second.remainingEnergy());
    }

    @Test void previousActiveStateDrivesLocalFourPhaseSignedCycle() {
        var state=ElectricEngineLogic.initial();
        for(int tick=1;tick<=80;tick++) {
            var pulse=ElectricEngineLogic.tick(state,32,32,16,tick);
            state=pulse.state();
            int expectedPiston=(tick/17)%4;
            assertEquals(expectedPiston,state.piston(), "tick "+tick);
            assertEquals(expectedPiston>1?-16:16,pulse.signedOutput(),"tick "+tick);
            assertEquals(0,pulse.remainingEnergy());
        }
        var priorActive=new ElectricEngineLogic.State(15,1,true);
        var nowCold=ElectricEngineLogic.tick(priorActive,0,32,16,34);
        assertEquals(2,nowCold.state().piston());assertFalse(nowCold.state().active());
        assertEquals(0,nowCold.signedOutput());
        var stillCold=ElectricEngineLogic.tick(nowCold.state(),0,32,16,51);
        assertEquals(2,stillCold.state().piston());assertFalse(stillCold.state().active());
    }

    @Test void validSourceModesUseExactCeilInputFloorOutputAndOwnPeriod() {
        var slow=ElectricEngineLogic.tick(new ElectricEngineLogic.State(0,0,false),2,32,16,1);
        assertEquals(1,slow.signedOutput());assertEquals(0,slow.remainingEnergy());
        var fast=ElectricEngineLogic.tick(new ElectricEngineLogic.State(31,0,true),64,32,16,1);
        assertEquals(32,fast.signedOutput());assertEquals(1,fast.state().piston());assertEquals(0,fast.remainingEnergy());
        var fastSecond=ElectricEngineLogic.tick(fast.state(),64,32,16,2);
        assertEquals(-32,fastSecond.signedOutput());assertEquals(2,fastSecond.state().piston());
        var fastHalf=ElectricEngineLogic.tick(new ElectricEngineLogic.State(31,0,false),32,32,16,1);
        assertEquals(32,fastHalf.remainingEnergy());assertEquals(0,fastHalf.signedOutput());
        assertThrows(IllegalArgumentException.class,()->new ElectricEngineLogic.State(-1,0,false));
        assertThrows(IllegalArgumentException.class,()->new ElectricEngineLogic.State(32,0,false));
        assertThrows(IllegalArgumentException.class,()->new ElectricEngineLogic.State(15,4,false));
    }
}
