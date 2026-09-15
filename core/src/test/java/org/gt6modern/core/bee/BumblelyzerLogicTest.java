// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Behavior lock for the pure Bumblelyzer recipe semantics (legacy RecipeMapBumblelyzer). */
class BumblelyzerLogicTest {

    @Test
    void unscannedBeeScansIntoSameSpeciesAndCasteWithLegacyCost() {
        for (int caste : new int[] {BumbleMeta.DRONE, BumbleMeta.PRINCESS,
                BumbleMeta.QUEEN, BumbleMeta.DEAD}) {
            BumbleItemState input = new BumbleItemState(610, caste, false);
            BumblelyzerLogic.Analysis analysis = BumblelyzerLogic.analyze(input).orElseThrow();

            assertFalse(analysis.passThrough());
            assertEquals(Optional.of(new BumbleItemState(610, caste, true)),
                input.scan(), "dead bees scan too: bumbleType(dead)=4 < 5");
            assertEquals(new BumbleItemState(610, caste, true), analysis.output());
            assertEquals(BumblelyzerLogic.HONEY_DROPS_MB, analysis.honeyDropsMb());
            assertEquals(BumblelyzerLogic.PAPER_TINY_PLATES_PER_BEE, analysis.paperTinyPlates());
            assertEquals(BumblelyzerLogic.SCAN_DURATION_TICKS, analysis.durationTicks());
            assertEquals(BumblelyzerLogic.ENERGY_UNITS_PER_TICK, analysis.energyUnitsPerTick());
        }
    }

    @Test
    void alreadyScannedBeePassesThroughInOneTickWithoutConsumption() {
        BumbleItemState input = new BumbleItemState(0, BumbleMeta.PRINCESS, true);
        BumblelyzerLogic.Analysis analysis = BumblelyzerLogic.analyze(input).orElseThrow();

        assertTrue(analysis.passThrough());
        assertEquals(input, analysis.output());
        assertEquals(0, analysis.honeyDropsMb());
        assertEquals(0, analysis.paperTinyPlates());
        assertEquals(BumblelyzerLogic.PASS_THROUGH_DURATION_TICKS, analysis.durationTicks());
        assertEquals(BumblelyzerLogic.ENERGY_UNITS_PER_TICK, analysis.energyUnitsPerTick());
    }

    @Test
    void everyCatalogSpeciesHasBothAnalyzerBranches() {
        for (org.gt6modern.core.bee.BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            BumbleItemState state = new BumbleItemState(species.id(), BumbleMeta.DRONE, false);
            BumblelyzerLogic.Analysis scan = BumblelyzerLogic.analyze(state).orElseThrow();
            assertEquals(new BumbleItemState(species.id(), BumbleMeta.DRONE, true),
                scan.output());
            BumblelyzerLogic.Analysis pass = BumblelyzerLogic.analyze(scan.output()).orElseThrow();
            assertTrue(pass.passThrough());
            assertEquals(scan.output(), pass.output());
        }
    }

    @Test
    void honeyAndHoneydewAreTheAcceptedReagentFluids() {
        assertTrue(BumblelyzerLogic.acceptsFluidPath("honey"));
        assertTrue(BumblelyzerLogic.acceptsFluidPath("honeydew"));
        assertTrue(BumblelyzerLogic.acceptsFluidPath("HONEY"));
        assertFalse(BumblelyzerLogic.acceptsFluidPath("water"));
        assertFalse(BumblelyzerLogic.acceptsFluidPath(null));
    }

    @Test
    void analysisRecordRejectsInconsistentCostOrPassThroughFlags() {
        BumbleItemState state = new BumbleItemState(0, BumbleMeta.DRONE, false);
        var scanned = new BumbleItemState(0, BumbleMeta.DRONE, true);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> new BumblelyzerLogic.Analysis(state, scanned, false, -1, 0, 64, 16));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> new BumblelyzerLogic.Analysis(state, scanned, false, 10, 1, 0, 16));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> new BumblelyzerLogic.Analysis(state, scanned, true, 0, 0, 1, 16));
    }
}
