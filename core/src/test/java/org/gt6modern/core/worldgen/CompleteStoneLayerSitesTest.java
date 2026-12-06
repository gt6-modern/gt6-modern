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

    @Test
    void explicitBlocksArePresentOnlyWhereDeclared() {
        var sites = CompleteStoneLayerSites.forSourceLine(162);
        long present = sites.stream().filter(site -> site.explicitBlock().isPresent()).count();
        assertEquals(9, (int) present);
        assertEquals(3, sites.size() - (int) present);
    }
}
