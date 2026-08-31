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
 * T128-CANDIDATE-REVIEW-1 (R5) fail-closed oracles: the conversion batch
 * (012-t128-modern-replacement.json, decision T128-TRIAGE-1) is locked as
 * the EXACT 73-key set - 33 fluid-texture rows with real fluid-sprite
 * evidence (FluidTypeClientExtensionTest) and 40 StarterRecipeMaps rows -
 * plus the misjudgment-class exclusions.
 */
class T128CandidateReview1Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    private static final String BATCH = "t128-modern-replacement-1";

    @Test
    void batchIsExactlySeventyThreeRowsInAFortyThirtyThreeSplit() throws IOException {
        Set<String> keys = new HashSet<>();
        int fluidRows = 0;
        int mapRows = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource") && BATCH.equals(row.get("reviewSource").getAsString())) {
                keys.add(row.get("sourceEntryKey").getAsString());
                assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
                String target = row.get("target").getAsString();
                if (target.startsWith("gt6modern:generated_asset_system/")) {
                    fluidRows++;
                    // Real fluid-sprite evidence (R5): D101 citations replaced.
                    assertTrue(row.get("evidence").getAsString().contains("FluidTypeClientExtensionTest"),
                        "fluid rows must cite the real sprite/tint test: " + target);
                    assertTrue(row.getAsJsonArray("testEvidence").toString()
                        .contains("FluidTypeClientExtensionTest"));
                } else if (target.startsWith("gt6modern:recipe_map/")) {
                    mapRows++;
                } else {
                    throw new IllegalStateException("unexpected target: " + target);
                }
            }
        }
        assertEquals(73, keys.size(), "exact key count, no extra rows");
        assertEquals(33, fluidRows, "33 fluid-texture rows");
        assertEquals(40, mapRows, "40 StarterRecipeMaps rows");
    }

    @Test
    void r5FluidTargetsAreTheExactThirtyThreeSet() throws IOException {
        Set<String> expected = Set.of(
            "aerotheum","biomass","blaze","butane","concrete","creosote","cryotheum",
            "diesel","ethanol","ethylene","fuel","glass","glue","helium_3","honey",
            "honeydew","ice","indigo","kerosine","latex","lubricant","mercury","milk",
            "oil","petrol","petrotheum","plastic","propane","propylene","pyrotheum",
            "steam","tea","molten_lithium"
        );
        Set<String> actual = new HashSet<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource") && BATCH.equals(row.get("reviewSource").getAsString())
                    && row.get("target").getAsString().startsWith("gt6modern:generated_asset_system/")) {
                actual.add(row.get("target").getAsString()
                    .substring("gt6modern:generated_asset_system/".length()));
            }
        }
        assertEquals(expected, actual, "exact fluid-target set (R4 corrections included)");
    }

    @Test
    void r5MapTargetsCoverExactlyFortyStarterRecipeMaps() throws IOException {
        Set<String> actual = new HashSet<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource") && BATCH.equals(row.get("reviewSource").getAsString())
                    && row.get("target").getAsString().startsWith("gt6modern:recipe_map/")) {
                actual.add(row.get("target").getAsString()
                    .substring("gt6modern:recipe_map/".length()));
            }
        }
        assertEquals(40, actual.size(), "40 distinct StarterRecipeMaps ids");
    }

    @Test
    void r2GoldenNoSystematicMisjudgmentClassConverted() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("decision") && "T128-TRIAGE-1".equals(row.get("decision").getAsString())) {
                String legacyId = row.get("legacyId").getAsString();
                assertFalse(legacyId.contains("materialicons/"), () -> legacyId);
                assertFalse(legacyId.contains("/machines/"), () -> legacyId);
                assertFalse(legacyId.contains("textures/model/"), () -> legacyId);
            }
        }
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
