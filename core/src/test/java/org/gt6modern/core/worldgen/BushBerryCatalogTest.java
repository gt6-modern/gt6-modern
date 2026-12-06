// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link BushBerryCatalog} (zero test references): the eight owned berry
 * registrations plus the string carrier, the id lookup, and the terrain-seeded selection. */
class BushBerryCatalogTest {
    @Test
    void entriesAreTheStringCarrierAndEightOwnedBerriesInOrder() {
        assertEquals(9, BushBerryCatalog.ENTRIES.size());
        assertEquals(
                java.util.List.of("string", "blueberry", "candleberry", "cranberry",
                        "currants_black", "currants_white", "currants_red", "blackberry",
                        "raspberry"),
                BushBerryCatalog.ENTRIES.stream().map(BushBerryCatalog.Berry::id).toList());
        assertEquals("minecraft:string", BushBerryCatalog.named("string").itemId());
    }

    @Test
    void ownedBerriesUseTheirStandaloneFoodItemAndCropTag() {
        BushBerryCatalog.Berry blueberry = BushBerryCatalog.named("blueberry");
        assertEquals("gt6modern:standalone_multi_item_food_110", blueberry.itemId());
        assertEquals("crop_blueberry", blueberry.cropTag());
        assertEquals("gt6modern:standalone_multi_item_food_190",
                BushBerryCatalog.named("raspberry").itemId());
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
    void seededSelectionIsDeterministicAndWithinTheTable() {
        for (int x = 0; x < 6; x++) {
            BushBerryCatalog.Berry first = BushBerryCatalog.at(12345L, x, -x);
            assertEquals(first, BushBerryCatalog.at(12345L, x, -x));
            assertTrue(BushBerryCatalog.ENTRIES.contains(first), "selection must come from the table");
        }
    }
}
