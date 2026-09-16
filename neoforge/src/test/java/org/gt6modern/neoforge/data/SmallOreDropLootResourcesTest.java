// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.SmallOreCarriers;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.junit.jupiter.api.Test;

/**
 * G03 resource locks: the {@code gt6modern:small_ore_drop} global loot
 * modifier is registered, every small-ore carrier is mapped, and the
 * D008 self-drop loot tables stay intact underneath.
 */
class SmallOreDropLootResourcesTest {
    private static JsonObject readResource(String path) throws Exception {
        try (InputStream input = SmallOreDropLootResourcesTest.class
            .getResourceAsStream(path)) {
            assertNotNull(input, "missing resource " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void globalLootModifierIsRegisteredAsADataResource() throws Exception {
        JsonObject modifier = readResource(
            "/data/gt6modern/loot_modifiers/small_ore_drop.json");
        assertEquals("gt6modern:small_ore_drop", modifier.get("type").getAsString());
    }

    @Test
    void selfDropLootTablesStayIntactUnderneath() throws Exception {
        JsonObject table = readResource(
            "/data/gt6modern/loot_table/blocks/small_malachite_ore.json");
        assertEquals("minecraft:block", table.get("type").getAsString());
        var pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        var entry = pool.getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("gt6modern:small_malachite_ore", entry.get("name").getAsString());
        assertTrue(pool.toString().contains("survives_explosion"));
    }

    @Test
    void everySmallOreCarrierIsMapped() {
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                SmallOreCarriers.Carrier carrier = SmallOreCarriers.carriers().get(id);
                assertNotNull(carrier, () -> "small-ore carrier not mapped: " + id);
                assertEquals(family.material().id().value().path(),
                    carrier.materialPath());
            }
        }
    }

    @Test
    void secondaryHostsOnlyReferenceRegisteredDustItems() {
        for (SmallOreCarriers.Carrier carrier : SmallOreCarriers.carriers().values()) {
            if (carrier.secondaryHostPath().isPresent()) {
                ResourceLocation hostDust = ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", carrier.secondaryHostPath().get() + "_dust");
                assertTrue(
                    org.gt6modern.neoforge.registration.Gt6Items.materialFormItems()
                        .containsKey(hostDust),
                    () -> "host dust missing from registration: " + hostDust);
            }
        }
    }
}
