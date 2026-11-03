// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

class ChemicalPipeDamageResourceTest {
    @Test void chemicalTypeIsRegisteredWithNormalArmorAndMessage() throws Exception {
        try(var in=getClass().getResourceAsStream("/data/gt6modern/damage_type/chemical_pipe.json")) {
            assertNotNull(in);var json=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("gt6modern.chemical_pipe",json.get("message_id").getAsString());
            assertEquals("never",json.get("scaling").getAsString());
        }
        try(var in=getClass().getResourceAsStream("/data/minecraft/tags/damage_type/bypasses_armor.json")) {
            assertNotNull(in);assertFalse(new String(in.readAllBytes(),StandardCharsets.UTF_8).contains("gt6modern:chemical_pipe"));
        }
    }
}
