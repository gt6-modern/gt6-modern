// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Locks the three and only three batch-07 RANDOM_SMALL_GEM_ORE ledger flips. */
class T127gAventurineBAdjudicationTest {
    @Test
    void exactAventurineBRowsAreMigratedWithoutAbsorbingBatch06() throws IOException {
        JsonObject ledger = loadLedger();
        Map<String, JsonObject> rows = ledger.getAsJsonArray("items").asList().stream()
            .map(element -> element.getAsJsonObject())
            .collect(Collectors.toUnmodifiableMap(
                row -> row.get("id").getAsString(),
                Function.identity()
            ));

        assertEquals(
            List.of("fm-aventurineblack", "fm-aventurineblue", "fm-aventurinered"),
            rows.keySet().stream().filter(id -> id.matches("fm-aventurine(black|blue|red)"))
                .sorted().toList()
        );
        Map<String, String> migrated = Map.of(
            "fm-aventurineblack", "black_aventurine",
            "fm-aventurineblue", "blue_aventurine",
            "fm-aventurinered", "red_aventurine"
        );
        for (var expected : migrated.entrySet()) {
            String id = expected.getKey();
            JsonObject row = rows.get(id);
            assertEquals("flag-material", row.get("category").getAsString(), id);
            assertEquals("MIGRATED_NOW", row.get("ruling").getAsString(), id);
            assertEquals(expected.getValue(), row.get("unlockMaterial").getAsString(), id);
            assertEquals(
                "AventurineBMaterials + OverworldSmallOres + RandomSmallGemOres",
                row.get("modernRef").getAsString(),
                id
            );
            assertEquals(
                "T127G-MAT-RANDOM-GEM-AVENTURINE-B",
                row.get("implementedInTask").getAsString(),
                id
            );
        }

        // Aventurine-A rows were migrated by their own earlier slice (#86).
        for (String id : List.of(
            "fm-aventurinegreen", "fm-aventurinebrown", "fm-aventurineyellow"
        )) {
            JsonObject row = rows.get(id);
            assertEquals("MIGRATED_NOW", row.get("ruling").getAsString(), id);
            assertEquals(
                "T127G-MAT-RANDOM-GEM-AVENTURINE-A",
                row.get("implementedInTask").getAsString(),
                id
            );
        }

        JsonObject summary = ledger.getAsJsonObject("summary");
        assertEquals(221, summary.get("totalItems").getAsInt());
        assertEquals(81, summary.getAsJsonObject("byRuling").get("MIGRATED_NOW").getAsInt()); // P12-G02 custom runtime

        assertEquals(3, summary.getAsJsonObject("byRuling").get("DEFERRED-MATERIAL").getAsInt());
    }

    private static JsonObject loadLedger() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/t127g-deferred-adjudication.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
