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
 * T128-WORLDGEN-ADJ-2 (R4) fail-closed locks: batch 016 carries exactly
 * the four PFAA rows with keys/decisions/targets locked individually; the
 * worldgen needs-human remainder is exactly the nine ruled-deferral keys;
 * D125/D126 are locked as full tuples (id, category, ruling, decision,
 * legacyRef file/line) in the t127g ledger.
 */
class T128WorldgenAdj2Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    private static final Set<String> PFAA_KEYS = Set.of(
        "worldgen/pit.clay.pfaa.bentonite-d3396c6e73833900",
        "worldgen/pit.clay.pfaa.fullers-e477efd848ba3bd3",
        "worldgen/pit.clay.pfaa.kaolinite-f38c050974d2b966",
        "worldgen/pit.clay.pfaa.lateric-47ae4544ee80b957"
    );

    private static final Set<String> DEFERRAL_KEYS = Set.of(
        "worldgen/ore.bedrock.custom-e1c1b57d1d8993b5",
        "worldgen/ore.large.custom-74f52ed86de3986a",
        "worldgen/ore.small.custom-34b9dfe066682e85",
        "worldgen/ore.special.coltan-0d71ebcd09015559",
        "worldgen/overworld.bumblehives-92db0340fadb518e",
        "worldgen/overworld.structure.dungeon.large-1a3f01959ce33617",
        "worldgen/worldgencoltan-2c08ba2ea4e729e0",
        "worldgen/worldgendungeongt-1b6a54a60148eee6",
        "worldgen/worldgenhives-ea3c2613d32048ce"
    );

    @Test
    void batch016IsExactlyTheFourPfaaRowsWithFullTuples() throws IOException {
        Set<String> seen = new HashSet<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource")
                    && "t128-worldgen-adj-2".equals(row.get("reviewSource").getAsString())) {
                seen.add(row.get("sourceEntryKey").getAsString());
                assertEquals("PHASE_13_COMPAT", row.get("resolution").getAsString());
                assertEquals("T128-WORLDGEN-2", row.get("decision").getAsString());
                assertEquals("gt6modern:overworld_colored_clay_pits",
                    row.get("target").getAsString(), "PFAA rows target the clay-pit catalog");
                assertTrue(row.get("evidence").getAsString().contains("MD.PFAA.mLoaded"));
                assertTrue(row.get("evidence").getAsString().contains("weakClay"));
            }
        }
        assertEquals(PFAA_KEYS, seen, "batch 016 is exactly the four PFAA keys");
    }

    @Test
    void worldgenRemainderIsExactlyTheNineDeferralKeys() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        Set<String> actual = new HashSet<>();
        for (var element : triage.getAsJsonArray("needsHuman")) {
            JsonObject row = element.getAsJsonObject();
            if ("worldgen".equals(row.get("category").getAsString())) {
                actual.add(row.get("sourceEntryKey").getAsString());
            }
        }
        assertEquals(DEFERRAL_KEYS, actual, "exact key set, not an aggregate count");
    }

    @Test
    void d125AndD126AdjudicationRowsAreLockedAsFullTuples() throws IOException {
        JsonObject adjudication = load("migration/generated/t127g-deferred-adjudication.json");
        boolean d125 = false;
        boolean d126 = false;
        for (var element : adjudication.getAsJsonArray("items")) {
            JsonObject item = element.getAsJsonObject();
            String decision = item.has("decision") && item.get("decision").isJsonPrimitive()
                ? item.get("decision").getAsString() : "";
            if ("D125".equals(decision)) {
                d125 = "ss-ore.special.coltan".equals(item.get("id").getAsString())
                    && "gt-owned-structure".equals(item.get("category").getAsString())
                    && "DEFERRED-STRUCTURE".equals(item.get("ruling").getAsString())
                    && item.get("legacyRef").getAsJsonObject().get("file").getAsString()
                        .contains("Loader_Worldgen.java")
                    && item.get("legacyRef").getAsJsonObject().get("line").getAsInt() == 779
                    && item.get("specialCase").getAsString().contains("special-point planner");
            }
            if ("D126".equals(decision)) {
                d126 = "bh-overworld.bumblehives".equals(item.get("id").getAsString())
                    && "bumble-hive-machine-deferral".equals(item.get("category").getAsString())
                    && "DEFERRED-MACHINE".equals(item.get("ruling").getAsString())
                    && item.get("legacyRef").getAsJsonObject().get("line").getAsInt() == 635
                    && item.get("specialCase").getAsString().contains("MTE 32755");
            }
        }
        assertTrue(d125, "D125 full tuple (id/category/ruling/line/specialCase)");
        assertTrue(d126, "D126 full tuple (id/category/ruling/line/specialCase)");
        assertEquals(221, adjudication.getAsJsonObject("summary").get("totalItems").getAsInt());
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
