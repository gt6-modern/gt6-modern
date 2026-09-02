// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * T128-RCP-SRC-TEMPORARY: locks the exact 90-key arbitration for the pinned
 * {@code Loader_Recipes_Temporary.java} source path.
 */
class TemporaryRecipeResolutionLedgerTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Temporary.java";
    private static final String OPTIONAL_DECISION =
        "T128-RCP-SRC-TEMPORARY/optional-mod-gate";
    private static final String GRAPHITE_BLOCKER =
        "standalone-template-input-model-pending";
    private static final String COOLANT_BLOCKER =
        "item-fluid-to-fluid-shape-pending";
    private static final Pattern SOURCE_LINE = Pattern.compile("\\.java-(\\d+)-c\\d+-");

    @Test
    void batchOwnsExactlyThePinnedTemporaryKeys() throws IOException {
        JsonObject batch = load("migration/resolutions/021-t128-recipes-temporary.json");
        JsonObject coverage = load("migration/generated/semantic-coverage-ledger.json");

        Set<String> expected = new HashSet<>();
        for (var element : coverage.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE_PATH.equals(entry.get("sourcePath").getAsString())) {
                assertTrue(expected.add(entry.get("sourceEntryKey").getAsString()));
            }
        }

        Set<String> resolved = new HashSet<>();
        for (var element : batch.getAsJsonArray("entries")) {
            String key = element.getAsJsonObject().get("sourceEntryKey").getAsString();
            assertTrue(resolved.add(key), "duplicate resolution " + key);
            assertTrue(key.contains("loader_recipes_temporary.java"), key);
        }

        Set<String> unresolved = new HashSet<>();
        for (var element : batch.getAsJsonArray("unresolvedAudit")) {
            String key = element.getAsJsonObject().get("sourceEntryKey").getAsString();
            assertTrue(unresolved.add(key), "duplicate unresolved audit " + key);
            assertTrue(key.contains("loader_recipes_temporary.java"), key);
        }

        Set<String> classified = new HashSet<>(resolved);
        assertTrue(classified.addAll(unresolved), "resolved and unresolved sets overlap");

        assertEquals(90, expected.size());
        assertEquals(76, resolved.size());
        assertEquals(14, unresolved.size());
        assertEquals(expected, classified);
        assertEquals(SOURCE_PATH, batch.get("sourcePath").getAsString());
        assertTrue(batch.get("scopeNote").getAsString().contains("no source key outside"));
    }

    @Test
    void classificationIsFailClosedAndIntroducesNoDrop() throws IOException {
        JsonObject batch = load("migration/resolutions/021-t128-recipes-temporary.json");
        Map<String, Integer> resolutions = counts(batch, "resolution");
        Map<String, Integer> decisions = counts(batch.getAsJsonArray("entries"), "decision");
        Map<String, Integer> blockers = counts(
            batch.getAsJsonArray("unresolvedAudit"), "blockerCode"
        );

        assertEquals(76, resolutions.get("PHASE_13_COMPAT").intValue());
        assertEquals(1, resolutions.size());
        assertEquals(76, decisions.get(OPTIONAL_DECISION).intValue());
        assertEquals(1, decisions.size());
        assertEquals(2, blockers.get(GRAPHITE_BLOCKER).intValue());
        assertEquals(12, blockers.get(COOLANT_BLOCKER).intValue());
        assertEquals(2, blockers.size());

        JsonObject summary = batch.getAsJsonObject("resolutionSummary");
        assertEquals(14, summary.get("UNREVIEWED").getAsInt());
        assertEquals(76, summary.get("PHASE_13_COMPAT").getAsInt());
        assertEquals(0, summary.get("PARTIALLY_MIGRATED").getAsInt());
        assertEquals(0, summary.get("MIGRATED").getAsInt());
        assertEquals(0, summary.get("INTENTIONAL_DROP").getAsInt());
        for (var element : batch.getAsJsonArray("entries")) {
            assertFalse(
                element.getAsJsonObject().get("resolution").getAsString()
                    .equals("INTENTIONAL_DROP")
            );
        }
        for (var element : batch.getAsJsonArray("unresolvedAudit")) {
            JsonObject entry = element.getAsJsonObject();
            assertEquals("UNREVIEWED", entry.get("status").getAsString());
            assertEquals("GT6_OWNED_PROVISIONAL", entry.get("classification").getAsString());
            assertFalse(entry.has("resolution"));
            assertFalse(entry.has("decision"));
        }
    }

    @Test
    void cleanInstallRowsKeepTheirExactCurrentMainBlockers() throws IOException {
        JsonObject batch = load("migration/resolutions/021-t128-recipes-temporary.json");
        Set<Integer> graphiteLines = Set.of(54, 55);
        Set<Integer> coolantLines = Set.of(64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75);
        Set<Integer> actualUnreviewed = new HashSet<>();

        for (var element : batch.getAsJsonArray("unresolvedAudit")) {
            JsonObject entry = element.getAsJsonObject();
            int line = sourceLine(entry);
            actualUnreviewed.add(line);
            assertEquals("UNREVIEWED", entry.get("status").getAsString());
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains("unconditional clean-install GT6-owned provisional"));

            if (graphiteLines.contains(line)) {
                assertEquals(GRAPHITE_BLOCKER, entry.get("blockerCode").getAsString());
                assertTrue(evidence.contains("MaterialFormVariant-only"));
                assertTrue(evidence.contains("zero-count standalone shape template"));
            } else {
                assertTrue(coolantLines.contains(line), "unexpected unresolved line " + line);
                assertEquals(COOLANT_BLOCKER, entry.get("blockerCode").getAsString());
                assertTrue(evidence.contains("requires at least one item output"));
                assertTrue(evidence.contains("does not admit Injector"));
            }
        }

        Set<Integer> expected = new HashSet<>(graphiteLines);
        expected.addAll(coolantLines);
        assertEquals(expected, actualUnreviewed);

        String itemInput = source(
            "core/src/main/java/org/gt6modern/core/recipe/RecipeItemInput.java"
        );
        assertTrue(itemInput.contains(
            "record RecipeItemInput(MaterialFormVariant variant, long itemCount)"
        ));
        String processingRecipe = source(
            "core/src/main/java/org/gt6modern/core/recipe/ProcessingRecipe.java"
        );
        assertTrue(processingRecipe.contains(
            "Processing recipe must have at least one output"
        ));
        String reviewedGenerator = source(
            "tools/migration/src/main/java/org/gt6modern/tools/migration/"
                + "ReviewedContentGenerator.java"
        );
        int allowedStart = reviewedGenerator.indexOf("ALLOWED_GENERALIZED_RECIPE_MAPS");
        int allowedEnd = reviewedGenerator.indexOf(");", allowedStart);
        String allowedMaps = reviewedGenerator.substring(allowedStart, allowedEnd);
        assertTrue(allowedMaps.contains("\"autoclave\", \"coke_oven\""));
        assertFalse(allowedMaps.contains("\"injector\""));

        JsonObject forms = load("migration/generated/form-item-block-catalog.json");
        assertTrue(hasStandaloneName(forms, "Extruder Shape (Rod)"));
        assertTrue(hasStandaloneName(forms, "Extruder Shape (Long Rod)"));
        assertTrue(hasVariant(forms, "gt6modern:graphite", "dust"));
        assertTrue(hasVariant(forms, "gt6modern:graphite", "stick"));
        assertTrue(hasVariant(forms, "gt6modern:graphite", "stick_long"));
        for (String material : Set.of("lapis", "lazurite", "sodalite")) {
            assertTrue(hasVariant(forms, "gt6modern:" + material, "dust"), material);
        }

        JsonObject fluids = load("migration/generated/fluid-catalog.json");
        for (String id : Set.of(
            "gt6modern:ic2coolant",
            "gt6modern:distilled_water",
            "gt6modern:spectral_dew",
            "gt6modern:potion_mineralwater"
        )) {
            assertTrue(hasFluid(fluids, id), id);
        }
        assertTrue(hasAlias(fluids, "water", "minecraft:water", "MODERN_REPLACEMENT"));
    }

    @Test
    void everyPhase13RowIsInsideAnExactOptionalModGate() throws IOException {
        JsonObject batch = load("migration/resolutions/021-t128-recipes-temporary.json");
        Map<Integer, String> expected = optionalGateByLine();
        Set<Integer> actual = new HashSet<>();

        for (var element : batch.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!entry.get("resolution").getAsString().equals("PHASE_13_COMPAT")) {
                continue;
            }
            int line = sourceLine(entry);
            actual.add(line);
            String gate = expected.get(line);
            assertTrue(gate != null, "unruled compatibility line " + line);
            assertEquals(OPTIONAL_DECISION, entry.get("decision").getAsString());
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains("MD." + gate + ".mLoaded"), evidence);
            assertTrue(evidence.contains("no independent GT6-owned clean-install"));
        }

        assertEquals(76, expected.size());
        assertEquals(expected.keySet(), actual);
    }

    private static Map<Integer, String> optionalGateByLine() {
        Map<Integer, String> gates = new LinkedHashMap<>();
        add(gates, "HEX", 164, 168);
        add(gates, "HOWL", 183, 184);
        add(gates, "HEE", 193, 194, 197, 198, 201, 202, 205, 206);
        add(gates, "TE_DRILLS", 211, 212, 213);
        add(gates, "MO", 217, 219, 221);
        add(gates, "NeLi",
            340, 341, 342, 343, 344, 347, 348,
            350, 351, 352, 353, 354, 355, 356, 357, 358,
            360, 361, 364, 365, 368, 369, 372, 373, 376, 377,
            475, 476, 477, 478, 479, 480);
        add(gates, "NePl", 493, 494, 495, 496, 497, 498, 499, 500, 501, 541);
        add(gates, "PFAA", 568, 569, 570, 571, 588, 589, 590, 591, 592);
        add(gates, "RH", 597, 598, 600, 601, 602, 605, 607);
        return gates;
    }

    private static void add(Map<Integer, String> gates, String gate, int... lines) {
        for (int line : lines) {
            assertTrue(gates.put(line, gate) == null, "duplicate fixture line " + line);
        }
    }

    private static int sourceLine(JsonObject entry) {
        Matcher matcher = SOURCE_LINE.matcher(entry.get("sourceEntryKey").getAsString());
        assertTrue(matcher.find(), entry.get("sourceEntryKey").getAsString());
        return Integer.parseInt(matcher.group(1));
    }

    private static Map<String, Integer> counts(JsonObject batch, String field) {
        return counts(batch.getAsJsonArray("entries"), field);
    }

    private static Map<String, Integer> counts(JsonArray entries, String field) {
        Map<String, Integer> counts = new HashMap<>();
        for (var element : entries) {
            String value = element.getAsJsonObject().get(field).getAsString();
            counts.merge(value, 1, Integer::sum);
        }
        return counts;
    }

    private static boolean hasStandaloneName(JsonObject catalog, String name) {
        for (var element : catalog.getAsJsonArray("standaloneItems")) {
            if (name.equals(element.getAsJsonObject().get("enUs").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasVariant(JsonObject catalog, String materialId, String form) {
        for (var element : catalog.getAsJsonArray("materialFormVariants")) {
            JsonObject entry = element.getAsJsonObject();
            if (!materialId.equals(entry.get("materialId").getAsString())) {
                continue;
            }
            for (var path : entry.getAsJsonArray("formPaths")) {
                if (form.equals(path.getAsString())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasFluid(JsonObject catalog, String id) {
        for (var element : catalog.getAsJsonArray("fluids")) {
            if (id.equals(element.getAsJsonObject().get("id").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAlias(
        JsonObject catalog, String legacyId, String target, String resolution
    ) {
        for (var element : catalog.getAsJsonArray("aliases")) {
            JsonObject entry = element.getAsJsonObject();
            if (legacyId.equals(entry.get("legacyId").getAsString())
                    && target.equals(entry.get("target").getAsString())
                    && resolution.equals(entry.get("resolution").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(source(relative)).getAsJsonObject();
    }

    private static String source(String relative) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return Files.readString(root.resolve(relative), StandardCharsets.UTF_8);
    }
}
