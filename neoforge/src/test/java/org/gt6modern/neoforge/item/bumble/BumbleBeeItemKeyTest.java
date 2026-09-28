// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpecies;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.junit.jupiter.api.Test;

class BumbleBeeItemKeyTest {

    /**
     * Shipped variants per species in legacy {@code MultiItemBumbles.make} order (pinned
     * {@code 3703e403} L582-L597): meta offsets {@code {0,1,2,4}} are the four plain castes
     * and {@code {5,6,7,9}} their scanned counterparts.
     */
    private static final int[] CASTES = {
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD,
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD
    };

    private static final int SCANNED_FIRST_VARIANT = 4;

    /**
     * English name suffixes in {@link #CASTES} order, restated verbatim from the pinned
     * legacy append chain {@code MultiItemBumbles.make} L590-L597. Kept independent of the
     * generator so a suffix change fails this contract instead of silently relabelling
     * every species.
     */
    private static final String[] EN_SUFFIXES = {
        " Drone", " Princess", " Queen", " (Dead)",
        " Drone (Scanned)", " Princess (Scanned)", " Queen (Scanned)", " (Dead & Scanned)"
    };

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

    /**
     * P12-#321: {@link BumbleBeeItem#getName} resolves these keys at runtime, so every
     * species/caste/scan triple must exist in both generated catalogs. The key-string tests
     * above could not catch the whole family going missing from the lang artifacts.
     */
    @Test
    void everySpeciesCasteVariantResolvesInBothCatalogs() {
        Map<String, String> english = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertEquals(english.keySet(), chinese.keySet(), "en_us/zh_cn key sets must match");

        int variants = 0;
        for (BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            for (int variant = 0; variant < CASTES.length; variant++) {
                String key = BumbleBeeItem.translationKey(
                    species.id(), CASTES[variant], variant >= SCANNED_FIRST_VARIANT);
                variants++;
                assertTrue(english.containsKey(key), "missing en_us key: " + key);
                assertTrue(chinese.containsKey(key), "missing zh_cn key: " + key);
                assertFalse(english.get(key).isBlank(), "blank en_us value: " + key);
                assertFalse(chinese.get(key).isBlank(), "blank zh_cn value: " + key);
                assertEquals(species.name() + EN_SUFFIXES[variant], english.get(key),
                    "en_us value must replay the legacy name plus suffix: " + key);
            }
        }
        assertEquals(640, variants, "species x caste x scan variants");
        assertEquals(640, english.keySet().stream()
                .filter(key -> key.startsWith("item.gt6modern.bumble.")).count(),
            "generated per-species bumble keys");
    }

    @Test
    void bumbleDeathMessageResolvesInBothCatalogs() {
        Map<String, String> english = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertEquals("%1$s was allergic to Bumblebees",
            english.get("death.attack.gt6modern.bumble"));
        assertEquals("%1$s 对熊蜂过敏",
            chinese.get("death.attack.gt6modern.bumble"));
    }
}
