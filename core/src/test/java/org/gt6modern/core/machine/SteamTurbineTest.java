// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SteamTurbineTest {
    @Test void allFifteenIndependentSourceParametersHaveThresholdEightTimesTankAndTwoTicks() {
        long[][] rows = {{48,16},{72,24},{96,32},{192,64},{288,96},{384,128},{384,128},{384,128},
            {768,256},{768,256},{1152,384},{1536,512},{2304,768},{3072,1024},{6144,2048}};
        for (long[] row : rows) {
            var turbine = new SteamTurbine(row[0], row[1]);
            assertEquals(row[0]*8, turbine.tankCapacity());
            assertEquals(row[0]-1, turbine.fill((int)row[0]-1, true));
            assertEquals(0, turbine.snapshot().steam());
            turbine.fill((int)row[0]-1, false);
            assertEquals(0, turbine.tick().signedOutput());
            assertEquals(row[0]-1, turbine.snapshot().steam());
            turbine.fill(1, false);
            var first = turbine.tick();
            assertEquals(row[0], first.consumedSteam());
            assertEquals(row[1]/2, first.signedOutput());
            assertEquals(row[0]/2, turbine.snapshot().pending());
            assertEquals(0, turbine.snapshot().steam());
            var second = turbine.tick();
            assertEquals(0, second.consumedSteam());
            assertEquals(first.signedOutput(), second.signedOutput());
            assertEquals(0, turbine.snapshot().pending());
            assertEquals(0, turbine.tick().signedOutput());
        }
    }
    @Test void localTwoHundredCondensateRatioSurvivesRoundingAndFreshRestore() {
        var turbine = new SteamTurbine(48,16);
        turbine.fill(199,false);
        assertEquals(new SteamTurbine.Tick(32,199,0,true), turbine.tick());
        assertEquals(199,turbine.snapshot().remainder());
        assertEquals(99,turbine.snapshot().pending());
        var fresh = new SteamTurbine(48,16); fresh.restore(turbine.snapshot());
        fresh.fill(201,false);
        assertEquals(0,fresh.tick().consumedSteam(),"pending energy must take precedence over the tank");
        assertEquals(201,fresh.snapshot().steam());
        assertEquals(2,fresh.tick().distilledWater());
        assertEquals(0,fresh.snapshot().remainder());
        assertEquals(100,fresh.snapshot().pending());
    }
    @Test void capacityAndWasteEnergyKeepSourceStorageRatherThanAnArtificialCap() {
        var turbine = new SteamTurbine(48,16);
        assertEquals(384,turbine.fill(Integer.MAX_VALUE,true));
        assertEquals(384,turbine.fill(Integer.MAX_VALUE,false));
        assertEquals(0,turbine.fill(1,false));
        assertEquals(32,turbine.tick().signedOutput());
        assertEquals(96,turbine.snapshot().storage());
        assertEquals(192,turbine.snapshot().pending());
        assertEquals(32,turbine.tick().signedOutput());
        assertEquals(192,turbine.snapshot().storage(),"source steam conversion is not input-packet capacity limited");
        assertEquals(32,turbine.tick().signedOutput());
        assertEquals(32,turbine.tick().signedOutput());
        assertEquals(0,turbine.tick().signedOutput());
        assertEquals(0,turbine.snapshot().storage(),"no receiver is required for source waste drain");
    }
    @Test void stopBlocksAdmissionButNotPaidPendingEnergyAndReverseClearsOnlyStorage() {
        var turbine = new SteamTurbine(48,16); turbine.fill(199,false); turbine.tick();
        assertEquals(3,turbine.snapshot().storage());
        turbine.fill(48,false); turbine.setStopped(true);
        assertEquals(0,turbine.fill(48,true)); assertEquals(0,turbine.fill(48,false));
        turbine.reverse();
        assertEquals(0,turbine.snapshot().storage()); assertEquals(99,turbine.snapshot().pending());
        assertEquals(48,turbine.snapshot().steam()); assertEquals(199,turbine.snapshot().remainder());
        assertEquals(-32,turbine.tick().signedOutput());
        assertEquals(48,turbine.tick().consumedSteam());
        assertEquals(0,turbine.plunge());
        turbine.setStopped(false); turbine.fill(100,false);
        assertEquals(100,turbine.plunge()); assertEquals(0,turbine.snapshot().steam());
    }
    @Test void everyModeRetainsSourceCapAndCeilingWasteDrain() {
        for (int mode=0;mode<=15;mode++) {
            var turbine = new SteamTurbine(48,16); turbine.setMode(mode); turbine.fill(384,false);
            long cap = mode==0 ? 32 : 32L*(16-mode)/16;
            assertEquals(cap>=8 ? cap : 0,turbine.tick().signedOutput());
            long spent=(96L*(16-mode)+15)/16;
            assertEquals(192-spent,turbine.snapshot().storage());
        }
    }
    @Test void invalidRestoreIsAtomicAndNeverNormalizesUnknownState() {
        var turbine=new SteamTurbine(48,16); turbine.fill(199,false); turbine.tick(); var before=turbine.snapshot();
        var bad = new SteamTurbine.Snapshot[]{
            new SteamTurbine.Snapshot(2,0,0,0,0,0,false,false),
            new SteamTurbine.Snapshot(1,385,0,0,0,0,false,false),
            new SteamTurbine.Snapshot(1,0,-1,0,0,0,false,false),
            new SteamTurbine.Snapshot(1,0,0,193,0,0,false,false),
            new SteamTurbine.Snapshot(1,0,0,0,200,0,false,false),
            new SteamTurbine.Snapshot(1,0,0,0,0,16,false,false),
            new SteamTurbine.Snapshot(1,0,Long.MAX_VALUE,0,0,0,false,false)};
        for (var value:bad) { assertThrows(IllegalArgumentException.class,()->turbine.restore(value)); assertEquals(before,turbine.snapshot()); }
    }
}
