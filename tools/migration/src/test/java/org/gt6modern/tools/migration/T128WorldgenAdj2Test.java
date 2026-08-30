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
import org.junit.jupiter.api.Test;

/**
 * T128-WORLDGEN-ADJ-2 locks: the captain-ruled follow-up batch
 * (016-t128-worldgen-adj-2.json) resolved the 5 resolvable draft rows -
 * ore.bedrock.russelite MIGRATED under D100 (the suspected omission was a
 * false positive: the legacy symbol carries the typo "russelite" while the
 * D100 NetherBedrockOres catalog registers the corrected "russellite") and
 * the 4 PFAA clay pits PHASE_13_COMPAT under the established foreign-mod
 * policy. The remaining worldgen rows (11) are exactly the ruled deferrals:
 * 7 from ADJ-1 (D123 DungeonGT reg+class, D098 flowers + 4 custom templates)
 * plus the D125 coltan pair and the D126 Overworld bumble-hive pair.
 */
class T128WorldgenAdj2Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void followUpBatchResolvedTheFiveRuledRows() throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        assertEquals(21_373, summary.get("unreviewedEntryCount").getAsInt());
        int migrated = 0;
        int phase13 = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource")
                    && row.get("reviewSource").getAsString().equals("t128-worldgen-adj-2")) {
                if ("MIGRATED".equals(row.get("resolution").getAsString())) {
                    migrated++;
                } else if ("PHASE_13_COMPAT".equals(row.get("resolution").getAsString())) {
                    phase13++;
                }
            }
        }
        assertEquals(1, migrated, "russelite -> D100 nether_bedrock_ores");
        assertEquals(4, phase13, "PFAA clay pits -> foreign-mod policy");
    }

    @Test
    void worldgenRemainderIsExactlyTheElevenRuledDeferrals() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertEquals(21_373, triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt());
        assertEquals(11, triage.getAsJsonObject("summary").getAsJsonObject("needsHumanByCategory")
            .get("worldgen").getAsInt());
        assertEquals(0, triage.getAsJsonObject("summary").get("machineDecided").getAsInt());
        // The t127g adjudication ledger carries the D125/D126 deferral rows.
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
