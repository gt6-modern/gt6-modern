// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.worldgen.WorldgenHives.HiveBiomeCategory;
import org.gt6modern.core.worldgen.WorldgenHives.HiveHost;
import org.gt6modern.core.worldgen.WorldgenHives.HiveSeed;
import org.junit.jupiter.api.Test;

/** Behavior lock for the pure {@code WorldgenHives} surface/cave/nether/end rules. */
class WorldgenHivesTest {

    private static HiveSeed surface(HiveBiomeCategory category, HiveHost host) {
        return WorldgenHives.resolveSurface(
            category == null ? List.of() : List.of(category), host);
    }

    @Test
    void biomeCategoryTableMatchesLegacyCheckOrder() {
        assertEquals(new HiveSeed(0x800080, 200), surface(HiveBiomeCategory.MAGICAL, HiveHost.GRASS));
        assertEquals(new HiveSeed(0x202020, 300), surface(HiveBiomeCategory.VOLCANIC, HiveHost.GRASS));
        assertEquals(WorldgenHives.END, surface(HiveBiomeCategory.END, HiveHost.GRASS));
        assertEquals(WorldgenHives.NETHER, surface(HiveBiomeCategory.NETHER, HiveHost.GRASS));
        assertEquals(new HiveSeed(0xFFC0C0, 800), surface(HiveBiomeCategory.SHROOM, HiveHost.GRASS));
        assertEquals(new HiveSeed(0x8080FF, 100), surface(HiveBiomeCategory.OCEAN_BEACH, HiveHost.GRASS));
        assertEquals(new HiveSeed(0x8080FF, 100), surface(HiveBiomeCategory.LAKE, HiveHost.GRASS));
        assertEquals(new HiveSeed(0x00FF00, 600), surface(HiveBiomeCategory.JUNGLE, HiveHost.GRASS));
        assertEquals(new HiveSeed(0xFFFFFF, 700), surface(HiveBiomeCategory.FROZEN, HiveHost.GRASS));
    }

    @Test
    void hostBlockTableMatchesLegacy() {
        assertEquals(new HiveSeed(0xFFC0C0, 800), WorldgenHives.resolveHost(HiveHost.MYCELIUM));
        assertEquals(new HiveSeed(0xFF0000, 900), WorldgenHives.resolveHost(HiveHost.RED_SAND));
        assertEquals(new HiveSeed(0xFFFF00, 900), WorldgenHives.resolveHost(HiveHost.SAND));
        assertEquals(new HiveSeed(0xC0C0C0, 500), WorldgenHives.resolveHost(HiveHost.GRAVEL_OR_ROCK));
        assertEquals(new HiveSeed(0xFFDD99, 0), WorldgenHives.resolveHost(HiveHost.GRASS));
        assertEquals(new HiveSeed(0x604000, 0), WorldgenHives.resolveHost(HiveHost.DIRT));
        // Legacy fallback: magical purple is the default everywhere else.
        assertEquals(new HiveSeed(0x800080, 200), WorldgenHives.resolveHost(HiveHost.OTHER));
        assertEquals(new HiveSeed(0x800080, 200), surface(null, HiveHost.OTHER));
    }

    @Test
    void biomeCategoriesWinOverHostBlocks() {
        assertEquals(
            new HiveSeed(0xFFFFFF, 700),
            WorldgenHives.resolveSurface(
                List.of(HiveBiomeCategory.FROZEN), HiveHost.SAND));
    }

    @Test
    void firstMatchingBiomeCategoryWins() {
        HiveSeed seed = WorldgenHives.resolveSurface(
            List.of(HiveBiomeCategory.FROZEN, HiveBiomeCategory.JUNGLE), HiveHost.GRASS);
        assertEquals(new HiveSeed(0x00FF00, 600), seed);
    }

    @Test
    void waterHostShortCircuitsBeforeBiomeCategories() {
        // Legacy L155-156: water beside/below the contact wins over every biome class.
        assertEquals(new HiveSeed(0x8080FF, 100), WorldgenHives.WATER);
        assertEquals(WorldgenHives.WATER, WorldgenHives.resolveSurface(
            List.of(HiveBiomeCategory.FROZEN, HiveBiomeCategory.JUNGLE), HiveHost.WATER));
        assertEquals(WorldgenHives.WATER, WorldgenHives.resolveSurface(
            List.of(HiveBiomeCategory.MAGICAL), HiveHost.WATER));
        assertEquals(WorldgenHives.WATER, WorldgenHives.resolveSurface(null, HiveHost.WATER));
        assertEquals(WorldgenHives.WATER, WorldgenHives.resolveHost(HiveHost.WATER));
    }

    @Test
    void caveNetherAndEndBranchesAreFixedSeeds() {
        assertEquals(new HiveSeed(0xC0C0C0, 500), WorldgenHives.CAVE);
        assertEquals(new HiveSeed(0xAA0000, 300), WorldgenHives.NETHER);
        assertEquals(new HiveSeed(0x00AAAA, 400), WorldgenHives.END);
    }

    @Test
    void combFamilyFollowsStockedSpecies() {
        assertEquals(BumbleComb.HONEY, new HiveSeed(0xFFDD99, 0).comb());
        assertEquals(BumbleComb.JUNGLE, new HiveSeed(0x00FF00, 600).comb());
        assertEquals(BumbleComb.SHROOM, new HiveSeed(0xFFC0C0, 800).comb());
        assertEquals(BumbleComb.SANDY, new HiveSeed(0xFFFF00, 900).comb());
    }

    @Test
    void combCountScalesWithWorkforceAndNeverDropsBelowOne() {
        assertEquals(1, WorldgenHives.combCount(0));
        assertEquals(1, WorldgenHives.combCount(999));
        assertEquals(1, WorldgenHives.combCount(1000));
        assertEquals(5, WorldgenHives.combCount(5000));
        assertEquals(10, WorldgenHives.combCount(10000));
        // UT.Code.units rounds UP: mid-range workforces round to the next comb.
        assertEquals(2, WorldgenHives.combCount(1500));
        assertEquals(1, WorldgenHives.combCount(1));
    }
}
