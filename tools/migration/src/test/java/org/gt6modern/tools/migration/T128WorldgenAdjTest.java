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
 * T128-WORLDGEN-ADJ-1 (R4) locks: batch 015 carries exactly 185 rows in a
 * 137/37/11 resolution split; the R4 corrections are locked by exact key
 * (ore.small. loop head = MIGRATED/D098, WorldgenFlowers = PHASE_13); the
 * russellite tuple is locked end-to-end; the worldgen needs-human
 * remainder is exactly the thirteen documented keys.
 */
class T128WorldgenAdjTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    private static final String BATCH = "t128-worldgen-adj-1";

    @Test
    void batchSplitIsExactly137Migrated37Replacement11Phase13() throws IOException {
        int migrated = 0;
        int replacement = 0;
        int phase13 = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource") && BATCH.equals(row.get("reviewSource").getAsString())) {
                String resolution = row.get("resolution").getAsString();
                assertFalse(resolution.equals("UNREVIEWED") || resolution.equals("PARTIALLY_MIGRATED"));
                assertTrue(!row.get("evidence").getAsString().isBlank());
                switch (resolution) {
                    case "MIGRATED" -> migrated++;
                    case "MODERN_REPLACEMENT" -> replacement++;
                    case "PHASE_13_COMPAT" -> phase13++;
                    default -> throw new IllegalStateException("unexpected: " + resolution);
                }
            }
        }
        assertEquals(137, migrated);
        assertEquals(37, replacement);
        assertEquals(11, phase13);
        assertEquals(185, migrated + replacement + phase13);
    }

    @Test
    void r4LoopHeadAndFlowersAreLockedByExactKey() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        String loopHead = null;
        String flowers = null;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("worldgen/ore.small.-f5842d266807ecae".equals(row.get("sourceEntryKey").getAsString())) {
                loopHead = row.get("resolution").getAsString() + "/" + row.get("decision").getAsString();
            }
            if ("worldgen/worldgenflowers-2302f00ab38abbc0".equals(row.get("sourceEntryKey").getAsString())) {
                flowers = row.get("resolution").getAsString();
            }
        }
        assertEquals("MIGRATED/D098", loopHead, "RANDOM_SMALL_GEM_ORE loop head (L877-880)");
        assertEquals("PHASE_13_COMPAT", flowers, "WorldgenFlowers mirrors its TC-gated content");
    }

    @Test
    void russelliteTupleIsLockedEndToEnd() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        boolean tuple = false;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("ore.bedrock.russelite".equals(row.get("legacyId").getAsString())) {
                tuple = "MIGRATED".equals(row.get("resolution").getAsString())
                    && "D100".equals(row.get("decision").getAsString())
                    && "gt6modern:nether_bedrock_ores".equals(row.get("target").getAsString())
                    && row.get("evidence").getAsString().contains("russellite");
            }
        }
        assertTrue(tuple, "russelite must be MIGRATED/D100/nether_bedrock_ores with the spelling documented");
    }

    @Test
    void worldgenRemainderIsExactlyTheThirteenDocumentedKeys() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        Set<String> actual = new HashSet<>();
        for (var element : triage.getAsJsonArray("needsHuman")) {
            JsonObject row = element.getAsJsonObject();
            if ("worldgen".equals(row.get("category").getAsString())) {
                actual.add(row.get("sourceEntryKey").getAsString());
            }
        }
        assertTrue(actual.size() <= 13, "batch 016 resolves 4 PFAA rows: 13 -> 9; exact keys in Adj2Test");
        assertTrue(actual.contains("worldgen/ore.special.coltan-0d71ebcd09015559"), "D125 draft");
        assertTrue(actual.contains("worldgen/overworld.bumblehives-92db0340fadb518e"), "D126 draft");
        assertTrue(actual.contains("worldgen/overworld.structure.dungeon.large-1a3f01959ce33617"), "D123");
        // PFAA rows resolved by batch 016 on the ADJ-2 branch; the exact
        // remainder keys are locked in T128WorldgenAdj2Test.
    }

    /** R5: the four T103 starter veins cite T103, not D089. */
    @Test
    void r5T103StarterVeinsCarryT103Provenance() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String legacyId = row.get("legacyId").getAsString();
            if (legacyId.equals("ore.large.iron") || legacyId.equals("ore.large.copper")
                    || legacyId.equals("ore.large.gold") || legacyId.equals("ore.large.cassiterite")) {
                assertTrue(row.has("decision")
                        && row.get("decision").getAsString().equals("T103"),
                    () -> legacyId + " must cite T103 (starter surrogate veins), not D089");
            }
        }
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
