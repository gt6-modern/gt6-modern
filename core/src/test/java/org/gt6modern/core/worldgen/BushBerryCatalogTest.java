// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link BushBerryCatalog} (no dedicated core unit test before this one):
 * the eight owned berry registrations plus the string carrier, the id lookup, and the
 * terrain-seeded selection. */
class BushBerryCatalogTest {
    @Test
    void entriesAreTheStringCarrierAndEightOwnedBerriesInOrder() {
        assertEquals(9, BushBerryCatalog.ENTRIES.size());
        assertEquals(
                List.of("string", "blueberry", "candleberry", "cranberry",
                        "currants_black", "currants_white", "currants_red", "blackberry",
                        "raspberry"),
                BushBerryCatalog.ENTRIES.stream().map(BushBerryCatalog.Berry::id).toList());
    }

    @Test
    void everyRecordCarriesItsLegacyItemCropTagAndColorTuple() {
        assertRecord("string", "minecraft:string", "", 0x22cc22, 0x33cc33, 0x44cc44, 0xeeeeee);
        assertRecord("blueberry", food(110), "crop_blueberry", 0x22ff22, 0xffcccc, 0x6666dd, 0x0000ff);
        assertRecord("candleberry", food(130), "crop_candleberry", 0x44ff44, 0xccffcc, 0xaaffaa, 0xccffcc);
        assertRecord("cranberry", food(140), "crop_cranberry", 0x00dd00, 0xffcccc, 0x66ff66, 0xff0000);
        assertRecord("currants_black", food(150), "crop_currants_black", 0x33ff33, 0xaaaaaa, 0x66ff66, 0x111111);
        assertRecord("currants_white", food(160), "crop_currants_white", 0x33ff33, 0xaaaaaa, 0x66ff66, 0xeeeedd);
        assertRecord("currants_red", food(170), "crop_currants_red", 0x33ff33, 0xaaaaaa, 0x66ff66, 0xee0000);
        assertRecord("blackberry", food(180), "crop_blackberry", 0x11ff11, 0xffcccc, 0x663333, 0x331111);
        assertRecord("raspberry", food(190), "crop_raspberry", 0x11ff11, 0xffcccc, 0x664444, 0xffaaaa);
    }

    @Test
    void namedRejectsUnknownIdentity() {
        assertThrows(IllegalArgumentException.class, () -> BushBerryCatalog.named("nope"));
    }

    @Test
    void entriesAreImmutable() {
        assertThrows(UnsupportedOperationException.class,
                () -> BushBerryCatalog.ENTRIES.add(BushBerryCatalog.named("string")));
    }

    @Test
    void selectionSamplesCoordinatesHalvedAsInTheLegacySampler() {
        long seed = 12345L;
        for (int i = 0; i < 8; i++) {
            int x = i * 2;
            int z = -i * 2;
            assertEquals(BushBerryCatalog.at(seed, x, z), BushBerryCatalog.at(seed, x + 1, z + 1),
                    "legacy samples x / 2 and z / 2, so the odd neighbour must land on the same entry");
        }
    }

    @Test
    void selectionDependsOnTheSeedAndStaysInsideTheTable() {
        long baseSeed = 12345L;
        BushBerryCatalog.Berry reference = BushBerryCatalog.at(baseSeed, 0, 0);
        boolean seedMatters = false;
        for (long seed = baseSeed + 1; seed < baseSeed + 64 && !seedMatters; seed++) {
            seedMatters = !BushBerryCatalog.at(seed, 0, 0).equals(reference);
        }
        assertTrue(seedMatters, "the seed must select among the table entries");

        Set<BushBerryCatalog.Berry> seen = new HashSet<>();
        for (long seed = 0; seed < 64; seed++) {
            for (int x = 0; x < 24; x += 2) {
                BushBerryCatalog.Berry berry = BushBerryCatalog.at(seed, x, -x);
                assertTrue(BushBerryCatalog.ENTRIES.contains(berry), "selection must come from the table");
                seen.add(berry);
            }
        }
        assertTrue(seen.size() > 1, "different seed/coordinate pairs must not all select one entry");
    }

    /** seed|x|z|berry id fixtures: the expectation never recomputes the sampler under test. */
    private static final String[] FIXTURES = {
        "12345|0|0|currants_red",
        "12345|2|-3|currants_red",
        "12345|10|-10|currants_red",
        "12345|300|300|candleberry",
        "12345|-300|-300|cranberry",
        "12345|-2|3|currants_red",
        "12345|2|2|currants_red",
        "12345|3|3|currants_red",
        "0|0|0|currants_white",
        "0|2|-3|currants_white",
        "0|10|-10|currants_red",
        "0|300|300|candleberry",
        "0|-300|-300|raspberry",
        "0|-2|3|currants_white",
        "0|2|2|currants_white",
        "0|3|3|currants_white",
        "42|0|0|currants_red",
        "42|2|-3|currants_red",
        "42|10|-10|currants_red",
        "42|300|300|blackberry",
        "42|-300|-300|raspberry",
        "42|-2|3|currants_red",
        "42|2|2|currants_red",
        "42|3|3|currants_red",
        "-7|0|0|currants_white",
        "-7|2|-3|currants_white",
        "-7|10|-10|currants_white",
        "-7|300|300|currants_red",
        "-7|-300|-300|candleberry",
        "-7|-2|3|currants_white",
        "-7|2|2|currants_white",
        "-7|3|3|currants_white"
    };

    @Test
    void selectionMatchesTheFixtureTable() {
        for (String spec : FIXTURES) {
            String[] cells = spec.split("\\|", -1);
            long seed = Long.parseLong(cells[0]);
            int x = Integer.parseInt(cells[1]);
            int z = Integer.parseInt(cells[2]);
            assertEquals(cells[3], BushBerryCatalog.at(seed, x, z).id(),
                "berry for seed " + seed + " at " + x + "," + z);
        }
    }

    private static String food(int item) {
        return "gt6modern:standalone_multi_item_food_" + item;
    }

    private static void assertRecord(String id, String itemId, String cropTag,
            int bush, int bloom, int immature, int mature) {
        BushBerryCatalog.Berry berry = BushBerryCatalog.named(id);
        assertEquals(itemId, berry.itemId(), id + " item id");
        assertEquals(cropTag, berry.cropTag(), id + " crop tag");
        assertEquals(bush, berry.bush(), id + " bush color");
        assertEquals(bloom, berry.bloom(), id + " bloom color");
        assertEquals(immature, berry.immature(), id + " immature color");
        assertEquals(mature, berry.mature(), id + " mature color");
    }
}
