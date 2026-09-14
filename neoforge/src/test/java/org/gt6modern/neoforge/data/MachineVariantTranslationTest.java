// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.junit.jupiter.api.Test;

/**
 * P12-H05 S1: every catalog row with a literal legacy name resolves a per-variant
 * translation key that exists in both generated catalogs with reviewed zh_cn text.
 */
class MachineVariantTranslationTest {

    private static List<MachineCatalogEntry> variantNamedEntries() {
        List<MachineCatalogEntry> entries = new ArrayList<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.hasStaticLocalizedName() && !StarterTranslations.isSpecialCasedMachineName(entry)) {
                entries.add(entry);
            }
        }
        return entries;
    }

    @Test
    void staticNamedCatalogEntriesExist() {
        // The reviewed set is anchored to the pinned T127E catalog; a catalog
        // regeneration that changes this count must update the reviewed names.
        assertTrue(variantNamedEntries().size() >= 440, "unexpected catalog shrink");
    }

    @Test
    void variantKeysArePresentInBothCatalogs() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        for (MachineCatalogEntry entry : variantNamedEntries()) {
            String key = MachineBlockItem.variantKey(entry);
            assertEquals(entry.localisedName(), en.get(key), "en_us key: " + key);
            assertTrue(zh.containsKey(key), "zh_cn missing key: " + key);
            assertFalse(zh.get(key).equals(entry.localisedName()), "zh_cn value must differ: " + key);
        }
    }

    @Test
    void zhNamesAreUniquePerEnglishNameAndReviewed() {
        Map<String, String> zhByEnglish = new HashMap<>();
        for (MachineCatalogEntry entry : variantNamedEntries()) {
            String english = entry.localisedName();
            String zh = StarterTranslations.catalog(StarterTranslations.ZH_CN)
                .get(MachineBlockItem.variantKey(entry));
            String previous = zhByEnglish.put(english, zh);
            if (previous != null) {
                assertEquals(previous, zh, "inconsistent zh for " + english);
            }
        }
    }

    @Test
    void specialCasedLegacyIdsKeepBootstrapKeys() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        assertTrue(en.containsKey("machine.gt6modern.solid_bronze"));
        assertTrue(en.containsKey("machine.gt6modern.boiler_bronze"));
        assertTrue(en.containsKey("machine.gt6modern.tree_product.32736"));
    }
}
