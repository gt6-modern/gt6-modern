// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static java.util.Map.entry;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteStoneLayerSites} (zero test references): the pinned
 * clean-install inline ore tables. Pins each source line's site count, the D092 Y-band remap
 * (y-64, bottom clamped at -60), the per-site field validity and the optional explicit block. */
class CompleteStoneLayerSitesTest {
    private static final Map<Integer, Integer> EXPECTED_COUNTS = Map.ofEntries(
            entry(133, 1),
            entry(138, 1),
            entry(162, 12),
            entry(179, 13),
            entry(217, 4),
            entry(225, 3),
            entry(237, 3),
            entry(242, 3),
            entry(247, 4),
            entry(261, 1),
            entry(264, 2),
            entry(284, 2),
            entry(288, 6),
            entry(299, 1),
            entry(307, 1),
            entry(310, 3),
            entry(315, 9),
            entry(326, 9),
            entry(344, 10),
            entry(359, 5),
            entry(373, 2),
            entry(377, 4),
            entry(387, 7),
            entry(396, 6),
            entry(412, 2),
            entry(425, 2),
            entry(431, 2),
            entry(458, 1),
            entry(461, 1),
            entry(464, 1),
            entry(472, 2)
    );

    @Test
    void unknownSourceLinesReturnNoSites() {
        for (int line : new int[] {0, 1, 99, 100, 999}) {
            assertTrue(CompleteStoneLayerSites.forSourceLine(line).isEmpty(), "line " + line);
        }
    }

    @Test
    void everyKnownLineHasExpectedCountAndValidSites() {
        EXPECTED_COUNTS.forEach((line, expectedCount) -> {
            var sites = CompleteStoneLayerSites.forSourceLine(line);
            assertEquals(expectedCount.intValue(), sites.size(), "line " + line);
            for (StoneLayerOreSite site : sites) {
                assertNotNull(site.material(), "material @" + line);
                assertTrue(site.chanceDivisor() >= 1, "divisor @" + line);
                assertTrue(site.minimumYInclusive() >= -60, "clamped min @" + line);
                assertTrue(site.minimumYInclusive() <= site.maximumYInclusive(), "band @" + line);
                assertNotNull(site.biomes(), "biomes @" + line);
                assertNotNull(site.explicitBlock(), "explicitBlock @" + line);
            }
        });
    }

    @Test
    void yBandIsRemappedByMinusSixtyFourAndClampedAtMinusSixty() {
        // Line 133 (peridot) declares legacy 32..64, remapped to -32..0.
        StoneLayerOreSite site = CompleteStoneLayerSites.forSourceLine(133).get(0);
        assertEquals(-32, site.minimumYInclusive());
        assertEquals(0, site.maximumYInclusive());
        assertTrue(site.bandContains(-32));
        assertTrue(site.bandContains(0));
        assertFalse(site.bandContains(-33));
        assertFalse(site.bandContains(1));
    }

    @Test
    void yBandClampsALegacyZeroBottomToMinusSixty() {
        // Line 138 (nikolite) declares legacy 0..20: remapped to -64..-44 with the bottom clamped.
        StoneLayerOreSite site = CompleteStoneLayerSites.forSourceLine(138).get(0);
        assertEquals(-60, site.minimumYInclusive());
        assertEquals(-44, site.maximumYInclusive());
        assertTrue(site.bandContains(-60));
        assertTrue(site.bandContains(-44));
        assertFalse(site.bandContains(-61));
        assertFalse(site.bandContains(-43));
    }

    /** One legacy {@code StoneLayerOres} row of L162-174, in declaration order. */
    private record Line162(String material, int divisor, int minY, int maxY, String block) { }

    private static final java.util.List<Line162> LINE_162 = java.util.List.of(
            new Line162("emerald", 48, -48, -4, "minecraft:emerald_ore"),      // L163 U48 16..60
            new Line162("diamond", 128, -56, -40, "minecraft:diamond_ore"),    // L164 U128 8..24
            new Line162("lapis", 48, -48, -16, "minecraft:lapis_ore"),         // L165 U48 16..48
            new Line162("redstone", 32, -56, -40, "minecraft:redstone_ore"),   // L166 U32 8..24
            new Line162("cinnabar", 128, -56, -40, null),                       // L167 custom mod block
            new Line162("gold", 64, -56, -32, "minecraft:gold_ore"),           // L168 U64 8..32
            new Line162("gold", 32, -31, 0, "minecraft:gold_ore"),             // L169 U32 33..64 MESA
            new Line162("copper", 16, -44, -14, null),                          // L170 custom mod block
            new Line162("iron", 16, -24, 16, "minecraft:iron_ore"),            // L171 U16 40..80
            new Line162("coal", 8, -4, 36, "minecraft:coal_ore"),              // L172 U8 60..100
            new Line162("stone", 48, -60, 191, "minecraft:infested_stone"),    // L173 U48 0..255 monster_egg
            new Line162("salt", 32, -14, 16, null)                              // L174 custom mod block
    );

    @Test
    void line162CarriesTheExactLegacyMaterialBlockBandTable() {
        var sites = CompleteStoneLayerSites.forSourceLine(162);
        assertEquals(LINE_162.size(), sites.size(), "L162 declaration count");
        for (int i = 0; i < LINE_162.size(); i++) {
            Line162 expected = LINE_162.get(i);
            StoneLayerOreSite site = sites.get(i);
            String where = "L" + (163 + i) + " " + expected.material();
            assertEquals("gt6modern:" + expected.material(), site.material().toString(), where + " material");
            assertEquals(expected.divisor(), site.chanceDivisor(), where + " chance divisor");
            assertEquals(StoneLayerOreSite.chanceOf(expected.divisor()),
                    StoneLayerOreSite.chanceOf(site.chanceDivisor()), where + " legacy U/n chance");
            assertEquals(expected.minY(), site.minimumYInclusive(), where + " band bottom");
            assertEquals(expected.maxY(), site.maximumYInclusive(), where + " band top");
            assertEquals(expected.block(),
                    site.explicitBlock().map(java.util.function.Function.identity())
                            .map(Object::toString).orElse(null),
                    where + " explicit block");
        }
    }

    @Test
    void line162BiomeGroupsDistinguishTheBiomeSpecificRows() {
        var sites = CompleteStoneLayerSites.forSourceLine(162);
        assertFalse(sites.get(0).isBiomeAgnostic(), "L163 emerald is MOUNTAINS only");
        assertTrue(sites.get(1).isBiomeAgnostic(), "L164 diamond is biome agnostic");
        assertFalse(sites.get(6).isBiomeAgnostic(), "L169 gold is MESA only");
        assertEquals(3, sites.get(7).biomes().size(), "L170 copper declares MESA/DESERT/SAVANNA");
    }
}
