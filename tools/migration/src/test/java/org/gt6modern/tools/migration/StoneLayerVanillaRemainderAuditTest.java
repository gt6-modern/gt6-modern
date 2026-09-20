// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the complete T127G vanilla-stone remainder slice at Loader_Worldgen L107-L207. */
class StoneLayerVanillaRemainderAuditTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final List<Integer> LAYER_LINES = List.of(
        110, 111, 112, 113, 114, 115, 116, 117, 118, 119,
        121, 122, 123, 125, 127, 129, 131, 133, 137, 138,
        141, 151, 162, 179, 197
    );
    private static final List<Integer> INLINE_LINES = List.of(
        134, 139, 142, 143, 144, 145, 146, 147, 148, 149,
        152, 153, 154, 155, 156, 157, 158, 159, 160,
        163, 164, 165, 166, 167, 168, 169, 170, 171, 172, 173, 174, 175, 176, 177,
        180, 181, 182, 183, 184, 185, 186, 187, 188, 189, 190, 191, 192, 193, 194, 195,
        198, 199, 200, 201, 202, 203, 204, 205
    );

    @Test
    void catalogEnumeratesEveryPinnedSourceSiteExactlyOnce() throws IOException {
        JsonObject catalog = loadCatalog();
        assertEquals(1, catalog.get("schemaVersion").getAsInt());
        assertEquals("T127G-SL-REM-VANILLA-L107-207", catalog.get("batchId").getAsString());
        assertEquals("3703e40308c8c030763fd6297dea8b210d2a77b1", catalog.get("legacyCommit").getAsString());
        assertEquals("L107-L207", catalog.get("sourceRange").getAsString());
        assertEquals("AUDITED_ZERO_RUNTIME_READY", catalog.get("outcome").getAsString());

        assertEquals(LAYER_LINES, lines(catalog.getAsJsonArray("layerAdds")));
        assertEquals(INLINE_LINES, lines(catalog.getAsJsonArray("inlineSites")));

        List<String> legacy = Files.readAllLines(repoRoot().resolve("legacy-reference")
            .resolve(catalog.get("legacyFile").getAsString()), StandardCharsets.UTF_8);
        List<Integer> measuredLayers = range(107, 207).stream()
            .filter(line -> legacy.get(line - 1).contains("StoneLayer.LAYERS.add("))
            .toList();
        List<Integer> measuredInline = range(107, 207).stream()
            .filter(line -> legacy.get(line - 1).contains("new StoneLayerOres("))
            .toList();
        assertEquals(LAYER_LINES, measuredLayers);
        assertEquals(INLINE_LINES, measuredInline);
        assertFalse(String.join("\n", legacy.subList(106, 207)).contains("addOreMaterial("));

        for (var element : catalog.getAsJsonArray("inlineSites")) {
            JsonObject site = element.getAsJsonObject();
            String sourceLine = legacy.get(site.get("line").getAsInt() - 1);
            if ("PHASE_13_COMPAT".equals(site.get("disposition").getAsString())) {
                assertTrue(sourceLine.contains(".mLoaded ?"), sourceLine);
            } else if (site.get("line").getAsInt() == 139) {
                assertTrue(sourceLine.contains("!MT.Nikolite.mHidden ?"), sourceLine);
            } else {
                assertFalse(sourceLine.contains(".mLoaded ?"), sourceLine);
            }
        }

        String stoneLayer = Files.readString(repoRoot().resolve(
            "legacy-reference/src/main/java/gregapi/worldgen/StoneLayer.java"
        ), StandardCharsets.UTF_8);
        assertTrue(stoneLayer.contains("ST.invalid(aStoneGT) ? Blocks.stone"));
        assertTrue(stoneLayer.contains("ST.invalid(aStoneGT) ? Blocks.cobblestone"));
        assertTrue(stoneLayer.contains("ST.invalid(aStoneGT) ? MT.Stone"));
    }

    @Test
    void cleanInstallAndForeignCompatBucketsAreConservedWithoutMigrationClaims() throws IOException {
        JsonObject catalog = loadCatalog();
        JsonObject summary = catalog.getAsJsonObject("summary");
        JsonArray layers = catalog.getAsJsonArray("layerAdds");
        JsonArray inline = catalog.getAsJsonArray("inlineSites");

        assertEquals(25, summary.get("layerAdds").getAsInt());
        assertEquals(58, summary.get("inlineSites").getAsInt());
        assertEquals(0, summary.get("directedInterfaces").getAsInt());
        assertEquals(25, count(layers, "cleanInstall", "true"));
        assertEquals(27, inline.asList().stream()
            .map(element -> element.getAsJsonObject().get("gate").getAsString())
            .filter(gate -> gate.startsWith("CLEAN_INSTALL"))
            .count());
        assertEquals(31, count(inline, "disposition", "PHASE_13_COMPAT"));
        assertEquals(27, count(inline, "disposition", "DEFERRED_PARENT_LAYER"));
        assertEquals(0, summary.get("runtimeReadyLayerAdds").getAsInt());
        assertEquals(0, summary.get("runtimeReadyInlineSites").getAsInt());
        layers.forEach(element -> assertFalse(
            element.getAsJsonObject().get("disposition").getAsString().contains("MIGRATED")
        ));
        inline.forEach(element -> assertFalse(
            element.getAsJsonObject().get("disposition").getAsString().contains("MIGRATED")
        ));
    }

    @Test
    void globalAuditArithmeticRemains123By156By40() throws IOException {
        JsonObject catalog = loadCatalog();
        JsonObject summary = catalog.getAsJsonObject("summary");
        assertEquals(123, 29 + summary.get("layerAdds").getAsInt() + 69);
        assertEquals(156, 72
            + summary.get("cleanInstallInlineSites").getAsInt()
            + summary.get("foreignConditionalInlineSites").getAsInt()
            + 26);
        assertEquals(40, 9 + summary.get("directedInterfaces").getAsInt() + 31);

        String registered = Files.readString(repoRoot().resolve(
            "core/src/main/java/org/gt6modern/core/material/StoneLayerMaterials.java"
        ), StandardCharsets.UTF_8);
        for (String missing : List.of("stone", "chert", "pumice", "eclogite", "greywacke", "migmatite", "dacite")) {
            assertFalse(registered.contains("gt6Modern(\"" + missing + "\")"), missing);
        }
        assertTrue(registered.contains("gt6Modern(\"basalt\")"));
    }

    @Test
    void adjudicationLedgerUsesTheTruthfulSliceBuckets() throws IOException {
        JsonObject ledger = JsonParser.parseString(Files.readString(
            repoRoot().resolve("migration/generated/t127g-deferred-adjudication.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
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

        assertEquals(3, summary.getAsJsonObject("byRuling").get("DEFERRED-MATERIAL").getAsInt());
        assertEquals(130, summary.getAsJsonObject("byRuling").get("PHASE_13_COMPAT").getAsInt()); // +1 Wastelands compat row
        assertEquals("grouped count lock: 76", specialCase(ledger, "sl-group-site-remainder")); // + granite 1: 94 - 18 migrated
        assertEquals("grouped count lock: 79", specialCase(ledger, "sl-group-inline-remainder"));
        assertEquals("grouped count lock: 31", specialCase(ledger, "sl-group-interface-remainder"));
        assertEquals(25, subgroupCount(ledger, "sl-group-site-remainder", "vanilla-l107-207"));
        assertEquals(51, subgroupCount(ledger, "sl-group-site-remainder", "other-loader-worldgen-ranges")); // + granite 1: 69 - 18
        assertEquals(27, subgroupCount(ledger, "sl-group-inline-remainder", "vanilla-l107-207-clean-install"));
        assertEquals(31, subgroupCount(ledger, "sl-group-inline-remainder", "vanilla-l107-207-foreign-conditional"));
        assertEquals(21, subgroupCount(ledger, "sl-group-inline-remainder", "other-loader-worldgen-ranges"));
        assertEquals("PHASE_13_COMPAT", subgroupClassification(
            ledger, "sl-group-inline-remainder", "vanilla-l107-207-foreign-conditional"
        ));
    }

    private static long count(JsonArray values, String property, String expected) {
        return values.asList().stream().filter(element -> {
            var value = element.getAsJsonObject().get(property);
            return value.isJsonPrimitive() && expected.equals(value.getAsString());
        }).count();
    }

    private static List<Integer> lines(JsonArray values) {
        return values.asList().stream()
            .map(element -> element.getAsJsonObject().get("line").getAsInt())
            .toList();
    }

    private static String specialCase(JsonObject ledger, String id) {
        return ledgerEntry(ledger, id).get("specialCase").getAsString();
    }

    private static int subgroupCount(JsonObject ledger, String rowId, String subgroupId) {
        return subgroup(ledger, rowId, subgroupId).get("count").getAsInt();
    }

    private static String subgroupClassification(JsonObject ledger, String rowId, String subgroupId) {
        return subgroup(ledger, rowId, subgroupId).get("classification").getAsString();
    }

    private static JsonObject subgroup(JsonObject ledger, String rowId, String subgroupId) {
        return ledgerEntry(ledger, rowId).getAsJsonArray("subgroups").asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(entry -> subgroupId.equals(entry.get("id").getAsString()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing subgroup " + subgroupId));
    }

    private static JsonObject ledgerEntry(JsonObject ledger, String id) {
        return ledger.getAsJsonArray("items").asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(entry -> id.equals(entry.get("id").getAsString()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing ledger entry " + id));
    }

    private static List<Integer> range(int first, int last) {
        return java.util.stream.IntStream.rangeClosed(first, last).boxed().toList();
    }

    private static JsonObject loadCatalog() throws IOException {
        return JsonParser.parseString(Files.readString(
            repoRoot().resolve("migration/generated/t127g-stone-layer-vanilla-l107-207.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
