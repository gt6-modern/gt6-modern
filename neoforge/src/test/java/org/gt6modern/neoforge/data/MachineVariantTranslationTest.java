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

    /** P12-H05 S2: catalog rows whose legacy concatenation replays to a real name. */
    private static List<MachineCatalogEntry> parameterizedEntries() {
        List<MachineCatalogEntry> entries = new ArrayList<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!entry.hasStaticLocalizedName()
                    && entry.hasReplayableLocalizedName()
                    && !StarterTranslations.isSpecialCasedMachineName(entry)) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private static MachineCatalogEntry entryByIdSuffix(String suffix) {
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.id().toString().endsWith(suffix)) return entry;
        }
        throw new AssertionError("missing catalog entry " + suffix);
    }

    @Test
    void staticNamedCatalogEntriesExist() {
        // The reviewed set is anchored to the pinned T127E catalog; a catalog
        // regeneration that changes this count must update the reviewed names.
        assertTrue(variantNamedEntries().size() >= 440, "unexpected catalog shrink");
    }

    @Test
    void replayableCountsMatchThePinnedCatalog() {
        // 904 concatenation rows in Loader_MultiTileEntities; 19 of them are
        // collapsed material/tier loops (15 metal-set rows + 4 tier-loop rows)
        // that keep the family-template placeholder; the other 2 delta rows are
        // the special-cased legacy ids counted separately below.
        assertEquals(446, variantNamedEntries().size());
        assertEquals(883, parameterizedEntries().size());
    }

    @Test
    void replayedEnglishNamesMatchLegacyConcatenations() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        // Kinetic_T[1] = Bronze (pinned MT.java L3690).
        assertEquals("Automatic Hammer (Bronze)",
            en.get(MachineBlockItem.variantKey(entryByIdSuffix("autotool/15001"))));
        // Bare material token with a resolved row symbol (MT.Ti steam turbine).
        assertEquals("Steam Turbine (Titanium)",
            en.get(MachineBlockItem.variantKey(entryByIdSuffix("energy_converter/1530"))));
        // VN[1] tier-code concatenation (pinned CS.java L154).
        assertEquals("Electric Heater (LV)",
            en.get(MachineBlockItem.variantKey(entryByIdSuffix("energy_converter/10001"))));
        assertEquals("Transformer (ULV-LV)",
            en.get(MachineBlockItem.variantKey(entryByIdSuffix("energy_converter/10040"))));
        // Legacy any-alias ANY.Quartz (pinned ANY.java L72/L131).
        assertEquals("Mold (Quartz)",
            en.get(MachineBlockItem.variantKey(entryByIdSuffix("tool_machine/1068"))));
    }

    @Test
    void replayedChineseNamesSpliceReviewedTerms() {
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertEquals("自动锤（青铜）",
            zh.get(MachineBlockItem.variantKey(entryByIdSuffix("autotool/15001"))));
        assertEquals("电热器（LV）",
            zh.get(MachineBlockItem.variantKey(entryByIdSuffix("energy_converter/10001"))));
        assertEquals("变压器（ULV-LV）",
            zh.get(MachineBlockItem.variantKey(entryByIdSuffix("energy_converter/10040"))));
        assertEquals("模具（石英）",
            zh.get(MachineBlockItem.variantKey(entryByIdSuffix("tool_machine/1068"))));
        // Material terminology must come from the reviewed vocabulary.
        assertTrue(zh.get(MachineBlockItem.variantKey(entryByIdSuffix("autotool/15001")))
            .contains("青铜"));
    }

    @Test
    void collapsedLoopRowsKeepTheFamilyPlaceholder() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        // The metal-set rows collapse 61 legacy material registrations into one
        // catalog row; they must not carry a fabricated per-material name.
        assertFalse(en.containsKey(MachineBlockItem.variantKey(entryByIdSuffix("storage_item/0177"))));
        assertFalse(en.containsKey(MachineBlockItem.variantKey(entryByIdSuffix("battery_box/10080939"))));
    }

    @Test
    void parameterizedKeysArePresentInBothCatalogs() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        for (MachineCatalogEntry entry : parameterizedEntries()) {
            String key = MachineBlockItem.variantKey(entry);
            assertTrue(en.containsKey(key), "en_us missing key: " + key);
            assertTrue(zh.containsKey(key), "zh_cn missing key: " + key);
            assertFalse(zh.get(key).equals(en.get(key)), "zh_cn value must differ: " + key);
        }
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
