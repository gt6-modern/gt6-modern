// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the Basaltic count update without changing ledger object cardinality. */
class BasalticStoneLayerAdjudicationTest {

    @Test
    void generatedLedgerUpdatesOnlyTheExistingLayerAggregate() throws IOException {
        JsonObject ledger = loadLedger();
        JsonObject summary = ledger.getAsJsonObject("summary");
        assertEquals(221, summary.get("totalItems").getAsInt()); // +1 mc-tree-products, +1 compat-bedrock-flower-wastelands
        // bush-berry integration (#78): mc-bush-berry and mc-small-ore-alt-hosts flip to MIGRATED_NOW (+2).
        // bedrock-ore-floor integration (#80): mc-bedrock-floor flips to MIGRATED_NOW (+1).
        // stone-layer indicator-rocks integration (#79): mc-sl-indicator-rocks flips to MIGRATED_NOW (+1).
        // tree-growth integration (#76): mc-tree-growth flips to MIGRATED_NOW and the split adds the mc-tree-products row (total 220).
        // tiger-eye-B integration from main: +3 fm rows flip to MIGRATED_NOW.
        // bedrock-flowers integration (#77): mc-bedrock-flowers flips to MIGRATED_NOW (+1).
        // The merged stone-site slice migrates Balas Ruby and Spinel (+2/-2).
        assertEquals(81, summary.getAsJsonObject("byRuling").get("MIGRATED_NOW").getAsInt()); // P12-G02 custom runtime

        assertEquals(
            3,
            summary.getAsJsonObject("byRuling").get("DEFERRED-MATERIAL").getAsInt()
        );

        List<JsonObject> items = ledger.getAsJsonArray("items").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();
        assertEquals("grouped count lock: 76", specialCase(items, "sl-group-site-remainder"));
        assertEquals("grouped count lock: 31",
            specialCase(items, "sl-group-interface-remainder"));
        assertEquals("grouped count lock: 79", specialCase(items, "sl-group-inline-remainder"));
        assertEquals(0, items.stream()
            .filter(item -> item.get("id").getAsString().startsWith("sl-basaltic-"))
            .count());
    }

    private static String specialCase(List<JsonObject> items, String id) {
        return items.stream()
            .filter(item -> id.equals(item.get("id").getAsString()))
            .findFirst()
            .orElseThrow()
            .get("specialCase")
            .getAsString();
    }

    private static JsonObject loadLedger() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/t127g-deferred-adjudication.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
