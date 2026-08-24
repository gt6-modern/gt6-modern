// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/**
 * T127G task 8 (D094): deterministic probability-semantics locks for the
 * per-block ore selection (WorldgenStoneLayers.java L96-L123/L148-L176 +
 * StoneLayerOres.java L87-L105). A scripted Random subclass pins every
 * roll exactly, so the legacy thresholds are asserted at their true
 * boundaries: band short-circuit before the roll, one
 * {@code nextInt(648648000)} per band-passing site, biome check after the
 * roll, band-edge small without consuming {@code nextBoolean}, first
 * successful placement wins, failed placement falls through.
 */
class StoneLayerOreSelectorTest {

    private static final MaterialId LIMESTONE = MaterialId.gt6Modern("limestone");
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");
    private static final MaterialId GRANITE = MaterialId.gt6Modern("granite");
    private static final MaterialId GRANITE_BLACK = MaterialId.gt6Modern("granite_black");
    private static final MaterialId DIORITE = MaterialId.gt6Modern("diorite");

    /** Scripted random: fixed rolls; any unexpected draw fails the test. */
    private static final class ScriptedRandom extends Random {
        private final long[] rolls;
        private final boolean[] booleans;
        private int rollIndex;
        private int booleanIndex;
        int rollsConsumed;
        int booleansConsumed;

        ScriptedRandom(long[] rolls, boolean... booleans) {
            this.rolls = rolls.clone();
            this.booleans = booleans.clone();
        }

        @Override
        public int nextInt(int bound) {
            assertEquals(
                648_648_000,
                bound,
                "the selector must roll nextInt((int)U) with U = 648648000"
            );
            if (rollIndex >= rolls.length) {
                throw new AssertionError("unexpected extra roll #" + rollsConsumed);
            }
            rollsConsumed++;
            long value = rolls[rollIndex++];
            assertTrue(value >= 0 && value < bound, "scripted roll out of range: " + value);
            return (int) value;
        }

        @Override
        public boolean nextBoolean() {
            if (booleanIndex >= booleans.length) {
                throw new AssertionError("unexpected extra nextBoolean #" + booleansConsumed);
            }
            booleansConsumed++;
            return booleans[booleanIndex++];
        }
    }

    /** Records every placement attempt (material, variant). */
    private static class RecordingPlacement
        implements StoneLayerOreSelector.OrePlacement {
        final List<String> attempts = new ArrayList<>();

        @Override
        public boolean place(MaterialId material, boolean small) {
            attempts.add(material.value().path() + (small ? ":small" : ":normal"));
            return true;
        }
    }

    @Test
    void chanceThresholdIsExactAtTheRollBoundaries() {
        // Interface pair (limestone over basalt): first site ilmenite
        // U8 = 81081000. Roll 81080999 places; roll 81081000 skips to the
        // rutile site whose scripted roll then fails hard.
        RecordingPlacement lowPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> lowChoice = StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -50,
            group -> false,
            new ScriptedRandom(new long[] {81_080_999L}, false),
            lowPlacement
        );
        assertTrue(lowChoice.isPresent());
        assertEquals("ilmenite", lowChoice.get().material().value().path());
        // mid-band y=-50 with the 50/50 boolean scripted false -> normal.
        assertEquals(List.of("ilmenite:normal"), lowPlacement.attempts);

        RecordingPlacement highPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> highChoice = StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -50,
            group -> false,
            new ScriptedRandom(new long[] {81_081_000L, 648_647_999L}),
            highPlacement
        );
        assertTrue(highChoice.isEmpty());
        assertTrue(highPlacement.attempts.isEmpty());
    }

    @Test
    void bandOutOfRangeConsumesNoRoll() {
        // StoneLayerOres.java L87: the band check short-circuits before the
        // draw — an out-of-band block consumes no random state.
        ScriptedRandom random = new ScriptedRandom(new long[0]);
        RecordingPlacement placement = new RecordingPlacement();
        // y = -20 is outside every migrated interface band (max -16).
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -20,
            group -> false, random, placement
        );
        assertTrue(choice.isEmpty());
        assertTrue(placement.attempts.isEmpty());
        assertEquals(0, random.rollsConsumed);
    }

    @Test
    void interfaceBandEdgesPlaceSmallWithoutConsumingNextBoolean() {
        // StoneLayerOres.java L100: y == minY || y == maxY forces small
        // without drawing nextBoolean.
        ScriptedRandom random = new ScriptedRandom(new long[] {0L});
        RecordingPlacement placement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -60,
            group -> false, random, placement
        );
        assertTrue(choice.isPresent());
        assertEquals(List.of("ilmenite:small"), placement.attempts);
        assertEquals(0, random.booleansConsumed);
    }

    @Test
    void interiorMidBandSplitsFiftyFiftyThroughNextBoolean() {
        // Interface mid-band: nextBoolean true -> small, false -> normal
        // (StoneLayerOres.java L100 RNGSUS.nextBoolean()).
        RecordingPlacement smallPlacement = new RecordingPlacement();
        StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -46,
            group -> false, new ScriptedRandom(new long[] {0L}, true), smallPlacement
        );
        assertEquals(List.of("ilmenite:small"), smallPlacement.attempts);

        RecordingPlacement normalPlacement = new RecordingPlacement();
        StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -46,
            group -> false, new ScriptedRandom(new long[] {0L}, false), normalPlacement
        );
        assertEquals(List.of("ilmenite:normal"), normalPlacement.attempts);
    }

    @Test
    void biomeCheckRunsAfterTheRollAndCanVeto() {
        // granite_black->basalt mid-band, biome match off: diamond
        // (agnostic) places; the JUNGLE-gated pink_diamond site behind it
        // must never be placed without a biome match even when its roll
        // passes.
        ScriptedRandom random = new ScriptedRandom(new long[] {
            648_647_999L, // diamond roll fails
            0L,           // pink_diamond roll passes -> biome veto
            648_647_999L  // graphite roll fails
        });
        RecordingPlacement placement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, BASALT, BASALT, GRANITE_BLACK, BASALT, List.of(), -46,
            group -> false, random, placement
        );
        assertTrue(choice.isEmpty());
        assertTrue(placement.attempts.isEmpty());

        // With the JUNGLE group matching, the same roll stream places
        // pink_diamond small (mid-band boolean scripted true).
        RecordingPlacement placed = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> jungled = StoneLayerOreSelector.select(
            false, BASALT, BASALT, GRANITE_BLACK, BASALT, List.of(), -46,
            group -> group == StoneLayerBiomeGroup.JUNGLE,
            new ScriptedRandom(new long[] {648_647_999L, 0L}, true),
            placed
        );
        assertTrue(jungled.isPresent());
        assertEquals("pink_diamond", jungled.get().material().value().path());
        assertEquals(List.of("pink_diamond:small"), placed.attempts);
    }

    @Test
    void deepslateHostAppliesSpecialTableThenFallsThrough() {
        // D094: a deepslate-family host first consults the DEEPSLATE table.
        // The roll script is derived from the table itself (counting the
        // band-passing sites at y=-50 in legacy order) so the lock tracks
        // the real band short-circuit order instead of a hand count.
        int y = -50;
        int rollIndex = 0;
        int redstoneRoll = -1;
        for (StoneLayerOreSite site : StoneLayerOreTables.DEEPSLATE_SITES) {
            if (!site.bandContains(y)) {
                continue;
            }
            if (site.isBiomeAgnostic()) {
                redstoneRoll = rollIndex; // redstone is the only agnostic site
            }
            rollIndex++;
        }
        int deepslateRollCount = rollIndex;
        assertTrue(redstoneRoll >= 0);

        long[] rolls = new long[deepslateRollCount];
        java.util.Arrays.fill(rolls, 648_647_999L);
        rolls[redstoneRoll] = 0L;
        ScriptedRandom random = new ScriptedRandom(rolls);
        RecordingPlacement placement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            true, GRANITE, GRANITE, GRANITE, GRANITE, List.of(), y,
            group -> false, random, placement
        );
        assertTrue(choice.isPresent());
        assertEquals("redstone", choice.get().material().value().path());
        assertEquals(List.of("redstone:normal"), placement.attempts);
        assertEquals(redstoneRoll + 1, random.rollsConsumed);
        assertEquals(0, random.booleansConsumed);

        // Differing wide window on the deepslate table selects small
        // (legacy substitution-boundary shape).
        RecordingPlacement smallPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> smallChoice = StoneLayerOreSelector.select(
            true, GRANITE, GRANITE, GRANITE, DIORITE, List.of(), y,
            group -> false, new ScriptedRandom(rolls), smallPlacement
        );
        assertEquals(List.of("redstone:small"), smallPlacement.attempts);
        assertTrue(smallChoice.isPresent());

        // Fall-through (D094 intentional difference): when every deepslate
        // roll fails and the strata form an interface, the interface table
        // runs afterwards — here with limestone over basalt strata.
        long[] fallThroughRolls = new long[deepslateRollCount + 1];
        java.util.Arrays.fill(fallThroughRolls, 648_647_999L);
        fallThroughRolls[deepslateRollCount] = 0L; // ilmenite
        RecordingPlacement fallPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> fell = StoneLayerOreSelector.select(
            true, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), y,
            group -> false,
            new ScriptedRandom(fallThroughRolls, true),
            fallPlacement
        );
        assertTrue(fell.isPresent());
        assertEquals("ilmenite", fell.get().material().value().path());
    }

    @Test
    void interiorStrataWithoutInlineSitesPlaceNothing() {
        // The task-7 bare entries keep empty inline tables: an interior
        // window places nothing and consumes no rolls.
        ScriptedRandom random = new ScriptedRandom(new long[0]);
        RecordingPlacement placement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, BASALT, BASALT, BASALT, BASALT, List.of(), -50,
            group -> true, random, placement
        );
        assertTrue(choice.isEmpty());
        assertTrue(placement.attempts.isEmpty());
        assertEquals(0, random.rollsConsumed);
    }

    @Test
    void interiorStrataRunTheMigratedInlineTable() {
        // T127G task 9 (D096): interior windows iterate the current
        // layer's inline table (WorldgenStoneLayers.java L152-L157). The
        // basalt_primary entry's first band-passing site at y=-50 is
        // peridot U32 (legacy band 0-32 -> remapped -60..-32).
        List<StoneLayerOreSite> basaltPrimary = java.util.stream.Stream.of(
                OverworldStoneLayers.layers().toArray(StoneLayerDefinition[]::new))
            .filter(definition -> definition.layerId().equals("basalt_primary"))
            .findFirst()
            .orElseThrow()
            .inlineSites();
        assertFalse(basaltPrimary.isEmpty());

        // Wide window equal (plus3 == minus3) -> normal variant, no
        // nextBoolean draw for interiors (the 50/50 rule is
        // interface-only, StoneLayerOres.java L100 vs L153).
        RecordingPlacement normalPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> normal = StoneLayerOreSelector.select(
            false, BASALT, BASALT, BASALT, BASALT, basaltPrimary, -50,
            group -> true, new ScriptedRandom(new long[] {0L}), normalPlacement
        );
        assertTrue(normal.isPresent());
        assertEquals("peridot", normal.get().material().value().path());
        assertEquals(List.of("peridot:normal"), normalPlacement.attempts);

        // Wide window differing -> small variant.
        RecordingPlacement smallPlacement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> small = StoneLayerOreSelector.select(
            false, BASALT, BASALT, BASALT, DIORITE, basaltPrimary, -50,
            group -> true, new ScriptedRandom(new long[] {0L}), smallPlacement
        );
        assertTrue(small.isPresent());
        assertEquals(List.of("peridot:small"), smallPlacement.attempts);
    }

    @Test
    void failedPlacementFallsThroughToTheNextSite() {
        // WorldgenStoneLayers.java L100/L106: placement failure continues
        // the iteration (legacy placeBlock false), so a missing block
        // family must not stop later sites.
        RecordingPlacement placement = new RecordingPlacement() {
            @Override
            public boolean place(MaterialId material, boolean small) {
                super.place(material, small);
                // Reject everything except rutile (the second site).
                return material.value().path().equals("rutile");
            }
        };
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, LIMESTONE, LIMESTONE, BASALT, BASALT, List.of(), -50,
            group -> false,
            new ScriptedRandom(new long[] {0L, 0L}, false, false),
            placement
        );
        assertTrue(choice.isPresent());
        assertEquals("rutile", choice.get().material().value().path());
        assertEquals(List.of("ilmenite:normal", "rutile:normal"), placement.attempts);
    }

    @Test
    void interfaceLookupIsDirected() {
        // topbottom(GraniteBlack, Basalt) is single-direction
        // (StoneLayer.java L144-146): the reversed pair has no entry, so
        // basalt-over-granite-black interfaces place nothing this batch.
        ScriptedRandom random = new ScriptedRandom(new long[0]);
        RecordingPlacement placement = new RecordingPlacement();
        Optional<StoneLayerOreSelector.OreChoice> choice = StoneLayerOreSelector.select(
            false, GRANITE_BLACK, GRANITE_BLACK, BASALT, BASALT, List.of(), -46,
            group -> true, random, placement
        );
        assertTrue(choice.isEmpty());
        assertEquals(0, random.rollsConsumed);
    }
}
