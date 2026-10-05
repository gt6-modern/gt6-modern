// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class B00EnergyMachineTranslationTest {

    private static final String[] VOLTAGES = {
            "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "PUV1"
    };

    private static String key(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        return "machine.gt6modern.variant." + path.replace('/', '.');
    }

    private static String batteryEn(boolean large, int index) {
        return (large ? "Large Battery Box (" : "Battery Box (") + VOLTAGES[index - 1] + ")";
    }

    private static String batteryZh(boolean large, int index) {
        return (large ? "大型电池箱（" : "电池箱（") + VOLTAGES[index - 1] + "）";
    }

    private static String chargerEn(boolean large, int index) {
        return (large ? "Large Crystal Charger (T" : "Crystal Charger (T") + index + ")";
    }

    private static String chargerZh(boolean large, int index) {
        return (large ? "大型水晶充电器（T" : "水晶充电器（T") + index + "）";
    }

    private static void assertBatteryFamily(Map<String, String> en, Map<String, String> zh,
                                            int startId, boolean large) {
        for (int i = 0; i < 9; i++) {
            int id = startId + i;
            int index = i + 1;
            String k = key("gt6modern:machine/battery_box/" + id);
            assertNotNull(en.get(k), "missing EN key " + k);
            assertNotNull(zh.get(k), "missing ZH key " + k);
            assertEquals(batteryEn(large, index), en.get(k), "EN mismatch for " + k);
            assertEquals(batteryZh(large, index), zh.get(k), "ZH mismatch for " + k);
        }
    }

    private static void assertChargerFamily(Map<String, String> en, Map<String, String> zh,
                                            int startId, boolean large) {
        for (int i = 0; i < 9; i++) {
            int id = startId + i;
            int index = i + 1;
            String k = key("gt6modern:machine/crystal_charger/" + id);
            assertNotNull(en.get(k), "missing EN key " + k);
            assertNotNull(zh.get(k), "missing ZH key " + k);
            assertEquals(chargerEn(large, index), en.get(k), "EN mismatch for " + k);
            assertEquals(chargerZh(large, index), zh.get(k), "ZH mismatch for " + k);
        }
    }

    @Test
    void allBatteryBoxVariantsHaveExactTranslations() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertBatteryFamily(en, zh, 10081, false);
        assertBatteryFamily(en, zh, 10091, true);
    }

    @Test
    void allCrystalChargerVariantsHaveExactTranslations() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertChargerFamily(en, zh, 10131, false);
        assertChargerFamily(en, zh, 10141, true);
    }
}
