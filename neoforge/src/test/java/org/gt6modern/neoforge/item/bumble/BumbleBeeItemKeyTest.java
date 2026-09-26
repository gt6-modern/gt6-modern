// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.bee.BumbleMeta;import org.junit.jupiter.api.Test;

class BumbleBeeItemKeyTest {
    @Test
    void buildsStableSpeciesTranslationKeys() {
        assertEquals("item.gt6modern.bumble.wild_bumblebee_drone",
            BumbleBeeItem.translationKey(0, BumbleMeta.DRONE, false));
        assertEquals("item.gt6modern.bumble.general_bumblemond_queen_scanned",
            BumbleBeeItem.translationKey(10530, BumbleMeta.QUEEN, true));
        assertEquals("item.gt6modern.bumble.bumble_in_black_dead",
            BumbleBeeItem.translationKey(10430, BumbleMeta.DEAD, false));
        assertEquals("item.gt6modern.bumble.jungle_bumblebee_t2_princess_scanned",
            BumbleBeeItem.translationKey(610, BumbleMeta.PRINCESS, true));
    }

    @Test
    void rejectsUnknownSpeciesAndCastes() {
        assertThrows(RuntimeException.class,
            () -> BumbleBeeItem.translationKey(40, BumbleMeta.DRONE, false));
        assertThrows(RuntimeException.class,
            () -> BumbleBeeItem.translationKey(0, 3, false));
    }
}
