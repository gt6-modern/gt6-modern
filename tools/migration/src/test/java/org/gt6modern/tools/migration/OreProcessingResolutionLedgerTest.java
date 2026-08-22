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
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * T127F batch C review fix (Important-1): locks the arbitration-table classification of the
 * ore-processing domain so static rows are never mislabeled as runtime-generated.
 *
 * <p>The 29 straight-line static Bath Pyrotheum rows of
 * {@code Loader_Recipes_Ores.java} L193–221 use concrete materials and the in-catalog
 * {@code crushed} form; their only "dynamic" tokens are the local aliases
 * {@code tStack}/{@code tPyrotheum} assigned once at L191–192 from concrete
 * {@code OP.chunkGt}/{@code MT.Pyrotheum.liquid} expressions. Their real blockers are the
 * missing {@code chunkGt} form, the unbound Pyrotheum fluid and the
 * {@code IL.TE_Slag_Rich}/{@code IL.IE_Slag} item symbols.</p>
 */
class OreProcessingResolutionLedgerTest {
    private static final Pattern LINE = Pattern.compile(
        "recipes/src-main-java-gregtech-loaders-c-loader_recipes_ores\\.java-(\\d+)-c\\d+-[a-z0-9]+-[0-9a-f]+"
    );

    @Test
    void staticPyrotheumRowsAreFormFluidItemPendingNotDynamic() throws IOException {
        JsonObject ledger = loadLedger();
        int corrected = 0;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            Matcher matcher = LINE.matcher(entry.get("sourceEntryKey").getAsString());
            if (!matcher.matches()) {
                continue;
            }
            int line = Integer.parseInt(matcher.group(1));
            String decision = entry.get("decision").getAsString();
            String evidence = entry.get("evidence").getAsString();
            if (line >= 193 && line <= 221) {
                assertEquals("T127F-C/form-fluid-item-pending", decision, "line " + line);
                assertTrue(evidence.contains("chunkGt"), "line " + line);
                assertTrue(evidence.contains("Pyrotheum"), "line " + line);
                assertTrue(evidence.contains("TE_Slag_Rich"), "line " + line);
                assertTrue(evidence.contains("NOT runtime-generated"), "line " + line);
                corrected++;
            } else {
                assertFalse(decision.equals("T127F-C/form-fluid-item-pending")
                    && !evidence.contains("chunkGt"), "line " + line);
            }
        }
        assertEquals(29, corrected);
    }

    @Test
    void decisionSummaryMatchesEntryCounts() throws IOException {
        JsonObject ledger = loadLedger();
        Map<String, Integer> actual = new HashMap<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            String decision = element.getAsJsonObject().get("decision").getAsString();
            actual.merge(decision, 1, Integer::sum);
        }
        JsonObject summary = ledger.getAsJsonObject("decisionSummary");
        assertEquals(actual.size(), summary.size());
        summary.entrySet().forEach(entry ->
            assertEquals(entry.getValue().getAsInt(), actual.get(entry.getKey()), entry.getKey())
        );
        assertEquals(296, actual.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(71, actual.get("T127F-C/dynamic-handler").intValue());
        assertEquals(29, actual.get("T127F-C/form-fluid-item-pending").intValue());
        // T127F batch D2 (D081): adding the crushedPurified/crushedCentrifuged(+Tiny) forms to
        // the core form catalog reclassifies the former form-pending rows; those whose
        // materials are outside the reviewed set (stone/gem families) shift to
        // material-pending. form-pending 95 -> 43, material-pending 69 -> 121.
        assertEquals(43, actual.get("T127F-C/form-pending").intValue());
        assertEquals(121, actual.get("T127F-C/material-pending").intValue());
        assertEquals(30, actual.get("T127F-C/item-symbol-pending").intValue());
    }

    @Test
    void ledgerRecordsTheCorrectionAndItsGenerator() throws IOException {
        JsonObject ledger = loadLedger();
        assertEquals(
            "tools/migration/scripts/generate-ore-processing-resolutions.ps1",
            ledger.get("generatedBy").getAsString()
        );
        assertTrue(ledger.get("correctionNote").getAsString().contains("dynamic-handler 100 -> 71"));
    }

    private static JsonObject loadLedger() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/resolutions/007-t127f-ore-processing-recipes.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
