// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Locks the platform pieces of the P12-G08 S1 slice: the {@code gt6modern:bumble}
 * damage type resource (legacy {@code DamageSourceBumble}, pinned legacy 3703e403)
 * bypasses armor via the vanilla damage-type tag and no other bypass tag.
 */
class BumbleDamageResourceTest {
    @Test
    void damageTypeResourceMatchesLegacySemantics() throws Exception {
        JsonObject json;
        try (InputStream in = getClass().getResourceAsStream("/data/gt6modern/damage_type/bumble.json")) {
            assertNotNull(in, "bumble damage type resource must exist");
            json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
        assertEquals("gt6modern.bumble", json.get("message_id").getAsString());
        assertEquals(0.0F, json.get("exhaustion").getAsFloat());
        assertEquals("never", json.get("scaling").getAsString());
    }

    @Test
    void bumbleDamageBypassesArmorOnly() throws Exception {
        try (InputStream in = getClass()
                .getResourceAsStream("/data/minecraft/tags/damage_type/bypasses_armor.json")) {
            assertNotNull(in);
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(text.contains("gt6modern:bumble"));
        }
        for (String other : new String[] {"bypasses_effects", "bypasses_enchantments",
                "bypasses_resistance"}) {
            try (InputStream in = getClass()
                    .getResourceAsStream("/data/minecraft/tags/damage_type/" + other + ".json")) {
                assertNotNull(in);
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(!text.contains("gt6modern:bumble"),
                    "bumble must not appear in " + other);
            }
        }
    }

    @Test
    void damageTypeKeyUsesTheModernNamespace() {
        assertEquals("gt6modern:bumble", BumbleDamage.TYPE.location().toString());
    }
}
