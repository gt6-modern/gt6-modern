// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.junit.jupiter.api.Test;

/**
 * P12-H05 S2 (Codex P1-1/P1-2 wiring): every replayable catalog machine variant must
 * resolve a generated {@code machine.gt6modern.variant.*} key in both locales from the
 * replayed legacy display-name expression; special-cased entries (bootstrap keys,
 * legacy loop templates, untracked-material loops) must keep their placeholder.
 *
 * <p>The special-case predicate under test is
 * {@link StarterTranslations#hasMachineVariantKey}, the same data-driven decision
 * {@code MachineBlockItem.getName()} uses, so a catalog entry and its generated key can
 * never disagree.
 */
class StarterMachineVariantTranslationTest {

    private static String path(MachineCatalogEntry entry) {
        return entry.id().path();
    }

    @Test
    void everyReplayableVariantHasKeyInBothLocales() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        int generated = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            String key = StarterTranslations.machineVariantTranslationKey(entry);
            if (!StarterTranslations.hasMachineVariantKey(entry)) {
                assertFalse(english.containsKey(key), "special-cased entry generated: " + key);
                continue;
            }
            generated++;
            assertTrue(english.containsKey(key), "missing en_us variant key: " + key);
            assertTrue(chinese.containsKey(key), "missing zh_cn variant key: " + key);
        }
        assertEquals(2068, generated, "replayable machine variant count");
    }

    @Test
    void replayedNamesMatchReviewedLegacyExpressions() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertEquals(
            "Steam Turbine (Bronze)",
            english.get("machine.gt6modern.variant.machine.energy_converter.1512"));
        assertEquals(
            "汽轮机（青铜）",
            chinese.get("machine.gt6modern.variant.machine.energy_converter.1512"));
        assertEquals(
            "Oven (Steel)",
            english.get("machine.gt6modern.variant.machine.basic_processing.20001"));
        assertEquals(
            "烤炉（钢）",
            chinese.get("machine.gt6modern.variant.machine.basic_processing.20001"));
        assertEquals(
            "Black Granite Anvil",
            english.get("machine.gt6modern.variant.machine.tool_machine.32026"));
        assertEquals(
            "Flux Heater (Lead)",
            english.get("machine.gt6modern.variant.machine.flux_compat.11001"));
        assertEquals(
            "Smelting Crucible (Quartz)",
            english.get("machine.gt6modern.variant.machine.tool_machine.1018"));
        assertEquals(
            "Electric Heater (LV)",
            english.get("machine.gt6modern.variant.machine.energy_converter.10001"));
    }

    /**
     * Codex r4096414997: the S2 baseline {@code a8ed51b55} published all 1,329 variant
     * keys dot-normalized ({@code machine.gt6modern.variant.machine.autotool.15001}).
     * Emitting the catalog id path verbatim would silently rename every key and break
     * translation resource packs written against that baseline, so the published
     * spelling is pinned here against the baseline artifact rather than the helper.
     */
    @Test
    void publishedVariantKeysKeepTheBaselineDotNormalizedSpelling() throws IOException {
        JsonObjectHolder en = new JsonObjectHolder("en_us");
        int variantKeys = 0;
        for (String key : en.keySet()) {
            if (!key.startsWith("machine.gt6modern.variant.")) continue;
            variantKeys++;
            assertFalse(key.contains("/"), "slash-normalized variant key: " + key);
        }
        assertEquals(2068, variantKeys, "published variant keys");
        assertEquals(
            "Automatic Hammer (Bronze)",
            en.value("machine.gt6modern.variant.machine.autotool.15001"));
    }

    @Test
    void generatedLangFilesCarryTheVariantKeysIdentically() throws IOException {
        JsonObjectHolder en = new JsonObjectHolder("en_us");
        JsonObjectHolder zh = new JsonObjectHolder("zh_cn");
        assertEquals(en.keySet(), zh.keySet(), "en_us/zh_cn variant key sets must match");
        int variantKeys = 0;
        for (String key : en.keySet()) {
            if (key.startsWith("machine.gt6modern.variant.")) variantKeys++;
            assertFalse(en.value(key).isBlank(), "blank en_us: " + key);
            assertFalse(zh.value(key).isBlank(), "blank zh_cn: " + key);
        }
        assertEquals(2068, variantKeys, "published variant keys");
        assertTrue(en.value("machine.gt6modern.variant.machine.energy_converter.1512")
            .contains("Steam Turbine"));
        assertTrue(zh.value("machine.gt6modern.variant.machine.basic_processing.20001")
            .contains("烤炉"));
        assertTrue(en.has("block.gt6modern.bumble_hive"));
        // The values are owned by the bumble-domain contributor on main, whose
        // addBumbleTranslations is a superset of the drift-fix stub this branch
        // carried; only the key's presence and the identical key sets are this branch's.
        assertEquals("Wild Bumblehive", en.value("block.gt6modern.bumble_hive"));
        assertEquals("野生大黄蜂巢", zh.value("block.gt6modern.bumble_hive"));
    }

    /** Minimal accessor over the generated lang JSON of one locale. */
    private static final class JsonObjectHolder {
        private final Map<String, Object> values;

        JsonObjectHolder(String locale) throws IOException {
            try (var reader = new java.io.InputStreamReader(
                getClass().getResourceAsStream("/assets/gt6modern/lang/" + locale + ".json"),
                java.nio.charset.StandardCharsets.UTF_8
            )) {
                var json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                Map<String, Object> map = new java.util.TreeMap<>();
                for (String key : json.keySet()) {
                    map.put(key, json.get(key));
                }
                this.values = map;
            }
        }

        Set<String> keySet() {
            return new TreeSet<>(values.keySet());
        }

        boolean has(String key) {
            return values.containsKey(key);
        }

        String value(String key) {
            return ((com.google.gson.JsonElement) values.get(key)).getAsString();
        }
    }
    @Test
    void sixtyMechanicalSafeNamesUseConcreteMaterialsAndReviewedChinesePieces() {
        int count = 0;
        for (var entry : org.gt6modern.core.machine.MachineCatalog.loadDefault().entries()) {
            if (!org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)) continue;
            String en = StarterTranslations.replayParameterizedMachineName(entry, false);
            String zh = StarterTranslations.replayParameterizedMachineName(entry, true);
            assertTrue(en.startsWith("Mechanical ") && en.endsWith(" Safe"));
            assertTrue(zh.startsWith("机械") && zh.endsWith("保险箱"));
            if (entry.legacyId() == 2000) {
                assertEquals("Mechanical Lead Safe", en);
                assertEquals("机械铅保险箱", zh);
            }
            count++;
        }
        assertEquals(60, count);
    }


    @Test
    void sixtyKeyLockedNamesUseConcreteMaterialsAndBothLocales() {
        var en = StarterTranslations.catalog(StarterTranslations.EN_US);
        var zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        int count = 0;
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)) continue;
            count++;
            String key = StarterTranslations.machineVariantTranslationKey(entry);
            assertTrue(en.get(key).startsWith("Key Locked ") && en.get(key).endsWith(" Safe"));
            assertTrue(zh.get(key).startsWith("钥匙锁") && zh.get(key).endsWith("保险箱"));
        }
        assertEquals(60, count);
        assertEquals("Key Locked Lead Safe", en.get("machine.gt6modern.variant.machine.storage_item.3000180"));
        assertEquals("钥匙锁铅保险箱", zh.get("machine.gt6modern.variant.machine.storage_item.3000180"));
        assertEquals("Key controlled", en.get("tooltip.gt6modern.key_locked_safe.key_controlled"));
        assertEquals("钥匙控制", zh.get("tooltip.gt6modern.key_locked_safe.key_controlled"));
    }
    @Test void allMaterialStorageNamesReplayTheSourceWithoutJavaExpressions() {
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            var entry = variant.entry(); assertTrue(StarterTranslations.hasMachineVariantKey(entry));
            for (String locale : java.util.List.of("en_us", "zh_cn")) {
                var value = StarterTranslations.catalog(locale).get(StarterTranslations.machineVariantTranslationKey(entry));
                assertTrue(value != null && !value.isBlank(), entry.id().toString());
                for (String raw : java.util.List.of("aMat", "getLocal", "MT.", "ANY.", "+")) assertFalse(value.contains(raw), value);
            }
        }
    }

    @Test void all180ChestLockerNamesAndInteractionHintsUseBothLocales() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        var variants = org.gt6modern.core.machine.MaterialChestLockerVariant.all();
        assertEquals(180, variants.size());
        for (var variant : variants) {
            var entry = variant.entry(); assertTrue(StarterTranslations.hasMachineVariantKey(entry));
            String key = StarterTranslations.machineVariantTranslationKey(entry);
            String en = english.get(key); String zh = chinese.get(key);
            assertTrue(variant.chest() ? en.endsWith(" Chest") : en.startsWith("Locker (") && en.endsWith(")"), en);
            assertTrue(variant.woodChest() ? zh.endsWith("强化木箱") : variant.metalChest() ? zh.endsWith("箱子") : zh.startsWith("装备柜（") && zh.endsWith("）"), zh);
            for (String raw : java.util.List.of("aMat", "getLocal", "MT.", "ANY.", "+")) {
                assertFalse(en.contains(raw), en); assertFalse(zh.contains(raw), zh);
            }
        }
        assertEquals("Lead reinforced wooden Chest", english.get("machine.gt6modern.variant.machine.storage_item.500178"));
        assertEquals("铅强化木箱", chinese.get("machine.gt6modern.variant.machine.storage_item.500178"));
        assertEquals("Lead Chest", english.get("machine.gt6modern.variant.machine.storage_item.0177"));
        assertEquals("铅箱子", chinese.get("machine.gt6modern.variant.machine.storage_item.0177"));
        assertEquals("Locker (Lead)", english.get("machine.gt6modern.variant.machine.storage_item.7300183"));
        assertEquals("装备柜（铅）", chinese.get("machine.gt6modern.variant.machine.storage_item.7300183"));
        assertEquals("Tungsten Chest", english.get("machine.gt6modern.variant.machine.storage_item.26"));
        assertEquals("Locker (Tungsten)", english.get("machine.gt6modern.variant.machine.storage_item.7326"));
        for (String suffix : java.util.List.of("material_chest.pincers", "material_chest.wrench", "material_locker.interact")) {
            String key = "tooltip.gt6modern." + suffix;
            assertTrue(english.containsKey(key), key); assertTrue(chinese.containsKey(key), key);
            assertFalse(english.get(key).isBlank()); assertFalse(chinese.get(key).isBlank());
        }
    }

    @Test
    void all120DrawerAndStandardNamesResolveConcreteMaterialsInBothGeneratedLocales() throws IOException {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        var generatedEnglish = new JsonObjectHolder("en_us");
        var generatedChinese = new JsonObjectHolder("zh_cn");
        var variants = org.gt6modern.core.machine.MaterialDrawerMassVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var entry = variant.entry();
            String key = StarterTranslations.machineVariantTranslationKey(entry);
            assertTrue(StarterTranslations.hasMachineVariantKey(entry), entry.id().toString());
            String en = english.get(key);
            String zh = chinese.get(key);
            assertTrue(en.startsWith(variant.drawer() ? "Compartment Drawer (" : "Mass Storage (") && en.endsWith(")"), en);
            assertTrue(zh.startsWith(variant.drawer() ? "分区抽屉（" : "海量存储（") && zh.endsWith("）"), zh);
            assertEquals(en, generatedEnglish.value(key), key);
            assertEquals(zh, generatedChinese.value(key), key);
            for (String raw : java.util.List.of("aMat", "getLocal", "MT.", "ANY.", "+")) {
                assertFalse(en.contains(raw), en);
                assertFalse(zh.contains(raw), zh);
            }
        }
        assertEquals("Compartment Drawer (Lead)", english.get("machine.gt6modern.variant.machine.storage_item.4000185"));
        assertEquals("分区抽屉（铅）", chinese.get("machine.gt6modern.variant.machine.storage_item.4000185"));
        assertEquals("Mass Storage (Lead)", english.get("machine.gt6modern.variant.machine.storage_item.6000186"));
        assertEquals("海量存储（铅）", chinese.get("machine.gt6modern.variant.machine.storage_item.6000186"));
        assertEquals("Compartment Drawer (Tungsten)", english.get("machine.gt6modern.variant.machine.storage_item.4026"));
        assertEquals("Mass Storage (Tungsten)", english.get("machine.gt6modern.variant.machine.storage_item.6026"));
    }

    @Test
    void existingDrawerAndStandardItemNamesRefreshAcrossLanguageReloadAndEnglishFallback() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        Map<String, net.minecraft.network.chat.Component> names = new java.util.LinkedHashMap<>();
        for (var variant : org.gt6modern.core.machine.MaterialDrawerMassVariant.all()) {
            var id = net.minecraft.resources.ResourceLocation.parse(variant.entry().id().toString());
            var stack = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(id).get().asItem().getDefaultInstance();
            names.put(StarterTranslations.machineVariantTranslationKey(variant.entry()), stack.getHoverName());
        }
        assertEquals(120, names.size());
        var previous = net.minecraft.locale.Language.getInstance();
        try {
            net.minecraft.locale.Language.inject(new DrawerMassLanguage(english));
            names.forEach((key, component) -> assertEquals(english.get(key), component.getString(), key));
            net.minecraft.locale.Language.inject(new DrawerMassLanguage(chinese));
            names.forEach((key, component) -> assertEquals(chinese.get(key), component.getString(), key));
            // Minecraft merges a partial selected locale over the canonical English catalog.
            var partialLocale = new java.util.HashMap<>(english);
            String overridden = "machine.gt6modern.variant.machine.storage_item.4000185";
            partialLocale.put(overridden, "Resource-pack drawer");
            net.minecraft.locale.Language.inject(new DrawerMassLanguage(partialLocale));
            names.forEach((key, component) -> assertEquals(
                key.equals(overridden) ? "Resource-pack drawer" : english.get(key), component.getString(), key));
        } finally {
            net.minecraft.locale.Language.inject(previous);
        }
    }

    private static final class DrawerMassLanguage extends net.minecraft.locale.Language {
        private final Map<String, String> values;
        DrawerMassLanguage(Map<String, String> values) { this.values = Map.copyOf(values); }
        @Override public String getOrDefault(String key, String fallback) { return values.getOrDefault(key, fallback); }
        @Override public boolean has(String key) { return values.containsKey(key); }
        @Override public boolean isDefaultRightToLeft() { return false; }
        @Override public net.minecraft.util.FormattedCharSequence getVisualOrder(net.minecraft.network.chat.FormattedText text) {
            return net.minecraft.util.FormattedCharSequence.forward(text.getString(), net.minecraft.network.chat.Style.EMPTY);
        }
    }

    @Test void all120HopperNamesAndTheirPublishedItemNamesResolveInBothLocales() {
        var en = StarterTranslations.catalog(StarterTranslations.EN_US);
        var zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        for (var variant : org.gt6modern.core.machine.MaterialHopperVariant.all()) {
            var key = StarterTranslations.machineVariantTranslationKey(variant.entry());
            assertTrue(en.get(key).endsWith(variant.queue() ? " Queue Hopper" : " Hopper"));
            assertTrue(zh.get(key).endsWith(variant.queue() ? "队列漏斗" : "漏斗"));
            var item = org.gt6modern.neoforge.registration.Gt6Items.catalogMachineBlockItems()
                .get(net.minecraft.resources.ResourceLocation.parse(variant.entry().id().toString())).get();
            var name = item.getName(item.getDefaultInstance());
            assertEquals(key, ((net.minecraft.network.chat.contents.TranslatableContents) name.getContents()).getKey());
        }
        assertEquals("Lead Hopper", en.get("machine.gt6modern.variant.machine.storage_item.8000190"));
        assertEquals("铅队列漏斗", zh.get("machine.gt6modern.variant.machine.storage_item.8200191"));
        for (String suffix : java.util.List.of("slots", "batch", "exact", "screwdriver", "monkey_wrench", "magnifier", "soft_hammer", "wrench")) {
            String key = "tooltip.gt6modern.hopper." + suffix;
            assertTrue(en.containsKey(key)); assertTrue(zh.containsKey(key));
        }
    }
}
