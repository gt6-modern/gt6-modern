// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the focused D099 T128 batch to exactly the three W-I1 source keys. */
class NetherSmallOreResolutionLedgerTest {
    @Test
    void ledgerContainsExactlyThreeTerminalWorldgenResolutions() throws IOException {
        JsonObject ledger = loadLedger();
        assertEquals(1, ledger.get("schemaVersion").getAsInt());
        assertEquals("t127g-nether-small-ores", ledger.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", ledger.get("reviewStatus").getAsString());

        List<JsonObject> entries = ledger.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();
        assertEquals(3, entries.size());
        assertEquals(
            List.of(
                "worldgen/ore.small.cinnabar-715b9e1c6ab01db5",
                "worldgen/ore.small.efrine-adcfcbfd7e01c7b2",
                "worldgen/ore.small.niter-6c15fdc45d1eae5e"
            ),
            entries.stream().map(entry -> entry.get("sourceEntryKey").getAsString()).toList()
        );
        entries.forEach(entry -> {
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals("gt6modern:nether_small_ores", entry.get("target").getAsString());
            assertEquals("D099", entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("Loader_Worldgen.java"));
            assertTrue(entry.getAsJsonArray("testEvidence").size() >= 3);
        });
    }

    private static JsonObject loadLedger() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/resolutions/010-t127g-nether-small-ores.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
