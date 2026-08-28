// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;
class ThermosStateTest {
 private static CeramicJugFluid fluid(long amount,long k, CeramicJugFluid.Phase phase,boolean acid,boolean plasma,boolean power,String component){return new CeramicJugFluid(FluidId.parse("minecraft:water"),amount,phase,acid,plasma,true,power,k,component);}
 @Test void exactLegacyLimitsAndIdentityAreFailClosed(){ThermosState t=new ThermosState();assertEquals(4000,ThermosState.CAPACITY_MB);assertEquals(883,ThermosState.MAX_TEMPERATURE_KELVIN);assertEquals(4000,t.insert(fluid(5000,883,CeramicJugFluid.Phase.LIQUID,false,false,false,"a"),false));assertEquals(1,t.maxStackSize(16));assertEquals(0,t.insert(fluid(1,883,CeramicJugFluid.Phase.LIQUID,false,false,false,"b"),false));assertEquals(0,new ThermosState().insert(fluid(1,884,CeramicJugFluid.Phase.LIQUID,false,false,false,"a"),false));assertEquals(0,new ThermosState().insert(fluid(1,300,CeramicJugFluid.Phase.GAS,false,false,false,"a"),false));assertEquals(0,new ThermosState().insert(fluid(1,300,CeramicJugFluid.Phase.LIQUID,true,false,false,"a"),false));assertEquals(0,new ThermosState().insert(fluid(1,300,CeramicJugFluid.Phase.LIQUID,false,true,false,"a"),false));assertEquals(0,new ThermosState().insert(fluid(1,300,CeramicJugFluid.Phase.LIQUID,false,false,true,"a"),false));}
 @Test void invalidRestoreDoesNotDestroyLiveState(){ThermosState t=new ThermosState();t.insert(fluid(1000,300,CeramicJugFluid.Phase.LIQUID,false,false,false,"a"),false);assertThrows(IllegalArgumentException.class,()->t.restore(new ThermosSnapshot(1,java.util.Optional.of(fluid(4001,300,CeramicJugFluid.Phase.LIQUID,false,false,false,"a")))));assertEquals(1000,t.contents().orElseThrow().amountMb());}
}
