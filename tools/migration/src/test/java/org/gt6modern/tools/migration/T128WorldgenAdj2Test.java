// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T128-WORLDGEN-ADJ-2 (R3) locks: batch 016 carries exactly the 4 PFAA
 * clay-pit rows (the russelite row moved to batch 015 with the spelling
 * normalization); the worldgen needs-human remainder is EXACTLY the
 * eleven evidence-backed deferral keys below, locked individually - not
 * merely as an aggregate count. Real invariants (every batch row terminal
 * with evidence) replace the former dead guard.
 */
class T128WorldgenAdj2Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    /** The exact eleven deferred worldgen keys (7 ADJ-1 deferrals + coltan pair D125 + hive pair D126). */
    private static final Set<String> DEFERRED_KEYS = Set.of(
        "worldgen/ore.bedrock.custom-e1c1b57d1d8993b5",
        "worldgen/ore.large.custom-74f52ed86de3986a",
        "worldgen/ore.small.-f5842d266807ecae",
        "worldgen/ore.small.custom-34b9dfe066682e85",
        "worldgen/ore.special.coltan-0d71ebcd09015559",
        "worldgen/overworld.bumblehives-92db0340fadb518e",
        "worldgen/overworld.structure.dungeon.large-1a3f01959ce33617",
        "worldgen/worldgencoltan-2c08ba2ea4e729e0",
        "worldgen/worldgendungeongt-1b6a54a60148eee6",
        "worldgen/worldgenflowers-2302f00ab38abbc0",
        "worldgen/worldgenhives-ea3c2613d32048ce"
    );

    @Test
    void batch016CarriesExactlyTheFourPfaaRows() throws IOException {
        int phase13 = 0;
        int migrated = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource")
                    && row.get("reviewSource").getAsString().equals("t128-worldgen-adj-2")) {
                // Real invariant: terminal resolution + evidence, no dead guard.
                String resolution = row.get("resolution").getAsString();
                assertFalse(resolution.equals("UNREVIEWED"));
                assertTrue(!row.get("evidence").getAsString().isBlank());
                if ("PHASE_13_COMPAT".equals(resolution)) {
                    phase13++;
                } else if ("MIGRATED".equals(resolution)) {
                    migrated++;
                }
            }
        }
        assertEquals(4, phase13, "the 4 PFAA clay pits");
        assertEquals(0, migrated, "russelite moved to batch 015 (spelling normalization)");
    }

    @Test
    void worldgenRemainderIsExactlyTheElevenDeferredKeys() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        Set<String> actual = new HashSet<>();
        for (var element : triage.getAsJsonArray("needsHuman")) {
            JsonObject row = element.getAsJsonObject();
            if ("worldgen".equals(row.get("category").getAsString())) {
                actual.add(row.get("sourceEntryKey").getAsString());
            }
        }
        assertEquals(DEFERRED_KEYS, actual,
            "the worldgen remainder must be exactly the eleven ruled deferrals, key by key"
        );
    }

    @Test
    void d125AndD126AdjudicationRowsAreLocked() throws IOException {
        JsonObject adjudication = load("migration/generated/t127g-deferred-adjudication.json");
        int deferrals = 0;
        for (var element : adjudication.getAsJsonArray("items")) {
            JsonObject item = element.getAsJsonObject();
            String decision = item.has("decision") && item.get("decision").isJsonPrimitive()
                ? item.get("decision").getAsString()
                : "";
            if ("D125".equals(decision) || "D126".equals(decision)) {
                deferrals++;
            }
        }
        assertEquals(2, deferrals, "D125 coltan DEFERRED-STRUCTURE + D126 hive DEFERRED-ENTITY");
        assertEquals(221, adjudication.getAsJsonObject("summary").get("totalItems").getAsInt());
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
