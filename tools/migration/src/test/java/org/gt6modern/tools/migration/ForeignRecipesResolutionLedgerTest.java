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
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Locks the T128 boundary review for Loader_Recipes_Foreign.java's 58 call sites. */
class ForeignRecipesResolutionLedgerTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Foreign.java";
    private static final String CATALOG_SOURCE_PATH = "legacy-reference/" + SOURCE_PATH;
    private static final String FORESTRY_DECISION =
        "T128-RCP-SRC-FOREIGN/FORESTRY_ONLY_COMPAT";
    private static final Pattern SOURCE_LINE = Pattern.compile(".*\\.java-(\\d+)-c\\d+-.*");

    private static final Set<Integer> BASE_CANNER_LINES = Set.of(44, 47);
    private static final Set<Integer> FORESTRY_LINES = Set.of(49, 50, 51, 67, 76);
    private static final Set<Integer> IE_ARC_LINES = Set.of(
        86, 87, 88, 89, 90, 91,
        93, 94, 95, 96, 97, 98, 99, 100,
        101, 102, 103, 104, 105, 106, 107, 108,
        109, 110, 111, 112, 113, 114, 115, 116,
        117, 118, 119, 120, 121, 122, 123, 124
    );
    private static final Set<Integer> IE_CRUSHER_LINES = Set.of(
        131, 132, 133, 134, 135, 136, 137, 138, 140, 141, 144, 147, 150
    );

    @Test
    void auditPartitionsExactlyThePinned58InventoryKeys() throws IOException {
        Path root = repoRoot();
        JsonObject resolution = load(root.resolve(
            "migration/resolutions/026-t128-recipes-foreign.json"
        ));
        JsonObject audit = resolution.getAsJsonObject("audit");
        JsonObject buckets = audit.getAsJsonObject("buckets");

        assertEquals(SOURCE_PATH, audit.get("sourcePath").getAsString());
        assertEquals(58, audit.get("inventoryCount").getAsInt());
        assertEquals(5, audit.get("resolvedCount").getAsInt());
        assertEquals(53, audit.get("unreviewedCount").getAsInt());
        assertEquals(BASE_CANNER_LINES, lines(buckets.getAsJsonArray("GT_BASE_CANNER_GAP")));
        assertEquals(FORESTRY_LINES, lines(buckets.getAsJsonArray("FORESTRY_ONLY_COMPAT")));
        assertEquals(IE_ARC_LINES, lines(buckets.getAsJsonArray("IE_ARC_GT_RECIPE_GAP")));
        assertEquals(IE_CRUSHER_LINES, lines(buckets.getAsJsonArray("IE_CRUSHER_GT_RECIPE_GAP")));

        LinkedHashSet<String> partition = new LinkedHashSet<>();
        buckets.entrySet().forEach(bucket -> bucket.getValue().getAsJsonArray().forEach(value ->
            assertTrue(partition.add(value.getAsString()), "duplicate audit key: " + value)
        ));
        assertEquals(inventoryKeys(root), partition);
    }

    @Test
    void onlyFiveForestryOnlyCallsEnterPhase13() throws IOException {
        JsonObject resolution = load(repoRoot().resolve(
            "migration/resolutions/026-t128-recipes-foreign.json"
        ));
        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(5, entries.size());

        LinkedHashSet<String> resolvedKeys = new LinkedHashSet<>();
        for (var element : entries) {
            JsonObject entry = element.getAsJsonObject();
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
            assertEquals(FORESTRY_DECISION, entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("MD.FR.mLoaded"));
            assertFalse(entry.has("target"), "compat deferral must not claim a runtime target");
            resolvedKeys.add(entry.get("sourceEntryKey").getAsString());
        }
        assertEquals(
            strings(resolution.getAsJsonObject("audit").getAsJsonObject("buckets")
                .getAsJsonArray("FORESTRY_ONLY_COMPAT")),
            resolvedKeys
        );
    }

    @Test
    void gtOwnedAndIeAuthoredRecipeFacetsRemainUnreviewed() throws IOException {
        Path root = repoRoot();
        SemanticCoverageGenerator.GeneratedFiles generated = SemanticCoverageGenerator.generate(
            root,
            root.resolve("migration/resolutions")
        );
        JsonObject ledger = JsonParser.parseString(generated.files().get(
            "migration/generated/semantic-coverage-ledger.json"
        )).getAsJsonObject();

        Map<Integer, String> stateByLine = new HashMap<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE_PATH.equals(entry.get("sourcePath").getAsString())) {
                stateByLine.put(entry.get("sourceLine").getAsInt(), entry.get("resolution").getAsString());
            }
        }
        assertEquals(58, stateByLine.size());
        FORESTRY_LINES.forEach(line -> assertEquals("PHASE_13_COMPAT", stateByLine.get(line)));
        BASE_CANNER_LINES.forEach(line -> assertEquals("UNREVIEWED", stateByLine.get(line)));
        IE_ARC_LINES.forEach(line -> assertEquals("UNREVIEWED", stateByLine.get(line)));
        IE_CRUSHER_LINES.forEach(line -> assertEquals("UNREVIEWED", stateByLine.get(line)));
        assertEquals(5, stateByLine.values().stream().filter("PHASE_13_COMPAT"::equals).count());
        assertEquals(53, stateByLine.values().stream().filter("UNREVIEWED"::equals).count());
    }

    @Test
    void catalogEvidenceKeepsNonRmIeCallsOutOfCoverage() throws IOException {
        JsonObject catalog = load(repoRoot().resolve("migration/generated/recipe-catalog.json"));
        Map<Integer, JsonObject> calls = new HashMap<>();
        for (var element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            JsonObject source = call.getAsJsonObject("source");
            if (CATALOG_SOURCE_PATH.equals(source.get("path").getAsString())) {
                calls.put(source.get("line").getAsInt(), call);
            }
        }
        assertEquals(58, calls.size());
        BASE_CANNER_LINES.forEach(line -> assertEquals("RM.Canner", receiver(calls, line)));
        assertEquals("RM.Squeezer", receiver(calls, 49));
        assertEquals("RM.Squeezer", receiver(calls, 50));
        assertEquals("RM.Squeezer", receiver(calls, 51));
        assertEquals("RM.Centrifuge", receiver(calls, 67));
        assertEquals("RM.Squeezer", receiver(calls, 76));
        IE_ARC_LINES.forEach(line -> assertNonRm(calls, line, "ArcFurnaceRecipe"));
        IE_CRUSHER_LINES.forEach(line -> assertNonRm(calls, line, "CrusherRecipe"));
    }

    private static void assertNonRm(Map<Integer, JsonObject> calls, int line, String receiver) {
        JsonObject call = calls.get(line);
        assertEquals(receiver, call.get("receiver").getAsString(), "line " + line);
        assertEquals("unresolved", call.get("status").getAsString(), "line " + line);
        assertEquals("non-rm-receiver", call.get("unresolvedReason").getAsString(), "line " + line);
    }

    private static String receiver(Map<Integer, JsonObject> calls, int line) {
        return calls.get(line).get("receiver").getAsString();
    }

    private static Set<String> inventoryKeys(Path root) throws IOException {
        JsonObject inventory = load(root.resolve("migration/generated/legacy-inventory.json"));
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        for (var element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE_PATH.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                keys.add(entry.get("entryKey").getAsString());
            }
        }
        assertEquals(58, keys.size());
        return keys;
    }

    private static Set<Integer> lines(JsonArray values) {
        LinkedHashSet<Integer> lines = new LinkedHashSet<>();
        for (var value : values) {
            Matcher matcher = SOURCE_LINE.matcher(value.getAsString());
            assertTrue(matcher.matches(), value.getAsString());
            assertTrue(lines.add(Integer.parseInt(matcher.group(1))), "duplicate line: " + value);
        }
        return lines;
    }

    private static Set<String> strings(JsonArray values) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        values.forEach(value -> result.add(value.getAsString()));
        return result;
    }

    private static JsonObject load(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
