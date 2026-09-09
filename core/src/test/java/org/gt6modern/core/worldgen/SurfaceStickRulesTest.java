// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SurfaceStickRulesTest {
    @Test void genericWoodHasExactlyThreeOfSixteenSpecialMaterialOutcomes() {
        String[] expected = {"wood_dead", "wood_mossy", "wood_rotten", "", "", "", "", "", "", "", "", "", "", "", "", ""};
        for (int roll = 0; roll < 16; roll++) {
            int value = roll;
            assertEquals(expected[roll], SurfaceStickRules.material("plains", bound -> { assertEquals(16, bound); return value; }));
        }
    }
    @Test void coldTaigaKeepsEarlierSpruceRuleWhileIceSwampAndDesertAreForced() {
        assertEquals("spruce", SurfaceStickRules.material("snowy_taiga", bound -> 15));
        assertEquals("birch", SurfaceStickRules.material("birch_forest", bound -> 15));
        assertEquals("jungle", SurfaceStickRules.material("jungle", bound -> 15));
        assertEquals("acacia", SurfaceStickRules.material("savanna", bound -> 15));
        assertEquals("dark_oak", SurfaceStickRules.material("dark_forest", bound -> 15));
        assertEquals("wood_frozen", SurfaceStickRules.material("snowy_plains", bound -> fail("forced ice rolled")));
        assertEquals("wood_mossy", SurfaceStickRules.material("swamp", bound -> fail("forced swamp rolled")));
        assertEquals("wood_dead", SurfaceStickRules.material("badlands", bound -> fail("forced desert rolled")));
    }
    @Test void fortuneGivesOnePlusUniformZeroThroughFortune() {
        assertEquals(4, SurfaceStickRules.fortuneCount(3, bound -> { assertEquals(4, bound); return 3; }));
        assertEquals(1, SurfaceStickRules.fortuneCount(0, bound -> { assertEquals(1, bound); return 0; }));
    }
}
