// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Locks the pinned-legacy gene model ({@code gregapi.item.bumble.IItemBumbleBee.Util},
 * legacy revision 3703e403): generation bounds, read clamping and the two-parent
 * inheritance completeness fixes.
 */
class BumbleGenesTest {
    @Test
    void generationStaysInsideTheLegacyBounds() {
        Random random = new Random(3703L);
        for (int i = 0; i < 1000; i++) {
            BumbleGenes genes = BumbleGenes.generate(300, 0.5F, true, true, false, random);
            assertTrue(genes.humidityMin() >= 0.0F);
            assertTrue(genes.humidityMax() >= 0.01F);
            assertTrue(genes.temperatureMin() >= 300 - 15 - 30);
            assertTrue(genes.temperatureMax() <= 300 + 15 + 30);
            assertTrue(genes.offspring() >= 1 && genes.offspring() <= 4);
            assertTrue(genes.workforce() >= 1 && genes.workforce() <= 10000);
            assertTrue(genes.aggressiveness() >= 100 && genes.aggressiveness() <= 10000);
            assertTrue(genes.lifespan() >= 1200 && genes.lifespan() <= 144000);
            assertTrue(genes.outsideActive());
            assertFalse(genes.insideActive());
            assertTrue(genes.dayActive());
            assertFalse(genes.nightActive());
        }
    }

    @Test
    void skylessGenerationIsInsideActiveWithoutWeatherGenes() {
        BumbleGenes genes = BumbleGenes.generate(280, 0.9F, false, false, true, new Random(1L));
        assertTrue(genes.insideActive());
        assertFalse(genes.outsideActive());
        assertFalse(genes.rainproof());
        assertFalse(genes.stormproof());
        assertTrue(genes.nightActive());
        // false,false night/day is corrected to both-active (legacy completeness fix).
        BumbleGenes broken = BumbleGenes.generate(280, 0.9F, false, false, false, new Random(2L));
        assertTrue(broken.dayActive());
        assertTrue(broken.nightActive());
    }

    @Test
    void rainproofChanceFollowsRainfall() {
        Random random = new Random(7L);
        int rainproof = 0;
        for (int i = 0; i < 10000; i++) {
            if (BumbleGenes.generate(300, 1.0F, true, true, false, random).rainproof()) rainproof++;
        }
        // Legacy: nextInt(10000) < rainfall * 10000 is always true at rainfall 1.0.
        assertEquals(10000, rainproof);
        int stormproof = 0;
        for (int i = 0; i < 10000; i++) {
            if (BumbleGenes.generate(300, 1.0F, true, true, false, random).stormproof()) stormproof++;
        }
        // Legacy: nextInt(20000) < 10000 at rainfall 1.0 -> a 50% chance.
        assertTrue(stormproof >= 4500 && stormproof <= 5500, "stormproof count " + stormproof);
    }

    @Test
    void inheritPicksPerGeneAndAppliesTheCompletenessFixes() {
        BumbleGenes princess = new BumbleGenes(0.1F, 0.2F, 200, 220, 2, 5000, 300, 60000,
                true, true, true, false, false, true);
        BumbleGenes drone = new BumbleGenes(0.5F, 0.6F, 300, 320, 4, 100, 5000, 1200,
                false, false, false, true, true, false);
        for (long seed = 0; seed < 200; seed++) {
            BumbleGenes child = BumbleGenes.inherit(princess, drone, new Random(seed));
            // Every inherited humidity value comes from one of the parents.
            assertTrue(child.humidityMin() == 0.1F || child.humidityMin() == 0.5F);
            assertTrue(child.temperatureMax() == 220 || child.temperatureMax() == 320);
            assertTrue(child.workforce() == 5000 || child.workforce() == 100);
            // The legacy false/false fixes can never produce a "works nowhere" bee.
            assertTrue(child.dayActive() || child.nightActive());
            assertTrue(child.insideActive() || child.outsideActive());
            // Read-side clamping holds even for extreme parent values.
            assertTrue(child.aggressiveness() >= 100 && child.aggressiveness() <= 10000);
        }
    }

    @Test
    void constructorClampsExtremeValues() {
        BumbleGenes genes = new BumbleGenes(-5.0F, 0.0F, 0, 0, -10, 0, -100, 1,
                false, false, false, false, false, false);
        assertEquals(0.0F, genes.humidityMin());
        assertEquals(0.01F, genes.humidityMax());
        assertEquals(1, genes.offspring());
        assertEquals(1, genes.workforce());
        assertEquals(100, genes.aggressiveness());
        assertEquals(1200, genes.lifespan());
        assertFalse(genes.dayActive() && !genes.nightActive());
    }

    @Test
    void environmentSuitChecksMirrorTheLegacyBoundVariants() {
        BumbleGenes genes = new BumbleGenes(0.2F, 0.6F, 290, 310, 2, 5000, 500, 60000,
                false, false, true, true, false, true);
        assertTrue(genes.temperatureSuits(290));
        assertTrue(genes.temperatureSuits(310));
        assertFalse(genes.temperatureSuits(311));
        assertTrue(genes.humiditySuits(0.5F));
        // Legacy humidity check is exclusive on the upper bound.
        assertFalse(genes.humiditySuits(0.6F));
    }
}
