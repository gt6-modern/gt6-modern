// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Ledger reconciliation locks for T127G-MAT-STONE-SITES. */
class T127gStoneSiteAdjudicationTest {
    @Test
    void sixNonFluoriteDependenciesAreMigratedWithoutAbsorbingRemainders()
            throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        JsonObject ledger = JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/t127g-deferred-adjudication.json")
        )).getAsJsonObject();
        JsonArray items = ledger.getAsJsonArray("items");

        for (String id : List.of(
            "sls-bromargyrite",
            "sls-dioptase",
            "sls-dolomite",
            "sls-phosphorite",
            "sls-red_phosphorus",
            "sls-alexandrite"
        )) {
            JsonObject item = require(items, id);
            assertEquals("stone-layer-site-material", item.get("category").getAsString());
            assertEquals("MIGRATED_NOW", item.get("ruling").getAsString());
            assertEquals("T127G-MAT-STONE-SITES", item.get("implementedInTask").getAsString());
            assertTrue(item.has("modernRef"));
        }

        JsonObject inlineRemainder = require(items, "sl-group-inline-remainder");
        assertEquals("DEFERRED-MATERIAL", inlineRemainder.get("ruling").getAsString());
        assertEquals("grouped count lock: 80", inlineRemainder.get("specialCase").getAsString());
        assertEquals("DEFERRED-MATERIAL", require(items, "sl-group-site-remainder")
            .get("ruling").getAsString());
        assertEquals("DEFERRED-MATERIAL", require(items, "sl-group-interface-remainder")
            .get("ruling").getAsString());

        JsonObject summary = ledger.getAsJsonObject("summary").getAsJsonObject("byRuling");
        assertEquals(36, summary.get("MIGRATED_NOW").getAsInt());
        assertEquals(41, summary.get("DEFERRED-MATERIAL").getAsInt());
    }

    @Test
    void fluoriteRowIsNotClaimedByThisBatch() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        JsonArray items = JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/t127g-deferred-adjudication.json")
        )).getAsJsonObject().getAsJsonArray("items");
        List<JsonObject> fluorite = items.asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(item -> item.get("category").getAsString()
                .equals("stone-layer-site-material"))
            .filter(item -> item.getAsJsonObject("legacyRef").get("symbol").getAsString()
                .equals("MT.FluoriteWhite"))
            .toList();
        assertEquals(1, fluorite.size());
        assertFalse(fluorite.get(0).has("implementedInTask")
            && fluorite.get(0).get("implementedInTask").getAsString()
                .equals("T127G-MAT-STONE-SITES"));
    }

    private static JsonObject require(JsonArray items, String id) {
        return items.asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(item -> item.get("id").getAsString().equals(id))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing ledger item: " + id));
    }
}
