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

        JsonObject bromargyrite = require(items, "sls-bromargyrite");
        assertEquals(
            "MT.OREMATS.Bromargyrite",
            bromargyrite.getAsJsonObject("legacyRef").get("symbol").getAsString()
        );
        assertEquals(262, bromargyrite.getAsJsonObject("legacyRef").get("line").getAsInt());
        JsonObject dolomite = require(items, "sls-dolomite");
        assertEquals("MT.Dolomite", dolomite.getAsJsonObject("legacyRef")
            .get("symbol").getAsString());
        assertEquals(299, dolomite.getAsJsonObject("legacyRef").get("line").getAsInt());

        JsonObject dioptaseFlag = require(items, "fm-dioptase");
        assertEquals("flag-material", dioptaseFlag.get("category").getAsString());
        assertEquals("MIGRATED_NOW", dioptaseFlag.get("ruling").getAsString());
        assertEquals("dioptase", dioptaseFlag.get("unlockMaterial").getAsString());
        assertEquals(
            "T127G-MAT-STONE-SITES",
            dioptaseFlag.get("implementedInTask").getAsString()
        );

        JsonObject inlineRemainder = require(items, "sl-group-inline-remainder");
        assertEquals("DEFERRED-MATERIAL", inlineRemainder.get("ruling").getAsString());
        assertEquals("grouped count lock: 79", inlineRemainder.get("specialCase").getAsString());
        assertEquals("DEFERRED-MATERIAL", require(items, "sl-group-site-remainder")
            .get("ruling").getAsString());
        assertEquals("DEFERRED-MATERIAL", require(items, "sl-group-interface-remainder")
            .get("ruling").getAsString());

        JsonObject alternateHosts = require(items, "mc-small-ore-alt-hosts");
        assertEquals("MIGRATED_NOW", alternateHosts.get("ruling").getAsString());
        assertEquals(
            "T127G-MC-SMALL-ORE-ALT-HOSTS",
            alternateHosts.get("decision").getAsString()
        );
        assertFalse(alternateHosts.has("deferredBatch"));

        JsonObject customSlots = require(items, "mc-custom-slot-templates");
        assertEquals("MIGRATED_NOW", customSlots.get("ruling").getAsString());
        assertEquals("D138", customSlots.get("decision").getAsString());
        assertFalse(customSlots.has("modelStatus"));
        assertFalse(customSlots.has("deferredBatch"));
        JsonObject treeProducts = require(items, "mc-tree-products");
        assertEquals("MIGRATED_NOW", treeProducts.get("ruling").getAsString());
        assertEquals("D140", treeProducts.get("decision").getAsString());
        assertFalse(treeProducts.has("deferredBatch"));

        JsonObject summary = ledger.getAsJsonObject("summary").getAsJsonObject("byRuling");
        assertEquals(81, summary.get("MIGRATED_NOW").getAsInt());
        assertEquals(3, summary.get("DEFERRED-MATERIAL").getAsInt());
        assertEquals(1, summary.get("DEFERRED-MACHINE").getAsInt());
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
