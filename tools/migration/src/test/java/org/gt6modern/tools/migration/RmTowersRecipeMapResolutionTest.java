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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the identity-only T128 review for the RM.java towers map slice. */
class RmTowersRecipeMapResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String SOURCE_PATH = "src/main/java/gregapi/data/RM.java";
    private static final String DECISION =
        "T128-RCP-RM-MAPS-TOWERS/MAP_IDENTITY_ONLY";
    private static final Set<Integer> SCOPE_LINES = Set.of(62, 63, 65, 66, 67, 68);

    private static final Map<Integer, String> KEY_BY_LINE = Map.of(
        62, "recipes/gt.recipe.other-f50d5ad67801b1c6",
        63, "recipes/gt.recipe.autocrafting-7699d875c04b411e",
        65, "recipes/gt.recipe.distillationtower-1a50548a11152e66",
        66, "recipes/gt.recipe.cryodistillationtower-0ea744d78228a9c4",
        67, "recipes/gt.recipe.steamcracking-c183b6fb8d833d19",
        68, "recipes/gt.recipe.catalyticcracking-4a836d9181613abb"
    );

    private static final Map<String, String> TARGET_BY_KEY = Map.of(
        KEY_BY_LINE.get(63), "gt6modern:autocrafter",
        KEY_BY_LINE.get(65), "gt6modern:distillation_tower",
        KEY_BY_LINE.get(66), "gt6modern:cryo_distillation_tower",
        KEY_BY_LINE.get(67), "gt6modern:steam_cracking",
        KEY_BY_LINE.get(68), "gt6modern:catalytic_cracking"
    );

    @Test
    void resolutionPartitionsExactlyTheClaimedSixInventoryRows() throws IOException {
        Path root = repoRoot();
        JsonObject resolution = resolution(root);
        JsonObject inventory = load(root.resolve("migration/generated/legacy-inventory.json"));
        JsonObject audit = resolution.getAsJsonObject("audit");
        JsonObject buckets = audit.getAsJsonObject("buckets");

        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        assertEquals(SOURCE_PATH, audit.get("sourcePath").getAsString());
        assertEquals(SCOPE_LINES, integers(audit.getAsJsonArray("scopeLines")));
        assertEquals(6, audit.get("scopeCount").getAsInt());
        assertEquals(5, audit.get("resolvedCount").getAsInt());
        assertEquals(1, audit.get("unreviewedCount").getAsInt());

        Set<String> existing = strings(
            buckets.getAsJsonArray("EXISTING_STARTER_RECIPE_MAP_IDENTITY")
        );
        Set<String> missing = strings(
            buckets.getAsJsonArray("NO_EXISTING_MODERN_DISPLAY_IDENTITY")
        );
        assertEquals(TARGET_BY_KEY.keySet(), existing);
        assertEquals(Set.of(KEY_BY_LINE.get(62)), missing);

        LinkedHashSet<String> partition = new LinkedHashSet<>(existing);
        assertTrue(partition.addAll(missing), "audit buckets must not overlap");
        assertEquals(inventoryKeys(inventory), partition);
    }

    @Test
    void onlyFiveExistingStarterIdentitiesBecomeModernReplacements() throws IOException {
        Path root = repoRoot();
        JsonObject resolution = resolution(root);
        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(5, entries.size());

        Map<String, String> actualTargets = new LinkedHashMap<>();
        for (var element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString());
            assertEquals(DECISION, entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("identity"));
            assertTrue(entry.get("evidence").getAsString().contains("not"));
            assertEquals(
                List.of("RmTowersRecipeMapResolutionTest"),
                stringsInOrder(entry.getAsJsonArray("testEvidence"))
            );
            actualTargets.put(key, entry.get("target").getAsString());
        }
        assertEquals(TARGET_BY_KEY, actualTargets);
        assertFalse(actualTargets.containsKey(KEY_BY_LINE.get(62)));

        SemanticCoverageGenerator.GeneratedFiles generated = SemanticCoverageGenerator.generate(
            root,
            root.resolve("migration/resolutions")
        );
        JsonObject ledger = JsonParser.parseString(generated.files().get(
            "migration/generated/semantic-coverage-ledger.json"
        )).getAsJsonObject();
        Map<Integer, JsonObject> rows = scopedLedgerRows(ledger);
        assertEquals(SCOPE_LINES, rows.keySet());
        assertEquals("UNREVIEWED", rows.get(62).get("resolution").getAsString());
        TARGET_BY_KEY.forEach((key, target) -> {
            int line = lineForKey(key);
            JsonObject row = rows.get(line);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertEquals(target, row.get("target").getAsString());
        });
    }

    @Test
    void pinnedDeclarationsMatchExistingConstantsWithoutFabricatingDidYouKnow() throws IOException {
        Path root = repoRoot();
        List<String> legacy = Files.readAllLines(
            root.resolve("legacy-reference").resolve(SOURCE_PATH),
            StandardCharsets.UTF_8
        );
        assertLine(legacy, 62, "DidYouKnow", "gt.recipe.other", "new RecipeMap");
        assertTrue(legacy.get(61).contains("Other = DidYouKnow"));
        assertLine(legacy, 63, "Autocrafter", "gt.recipe.autocrafting", "new RecipeMapAutocrafting");
        assertLine(legacy, 65, "DistillationTower", "gt.recipe.distillationtower", "new RecipeMap");
        assertLine(legacy, 66, "CryoDistillationTower", "gt.recipe.cryodistillationtower", "new RecipeMap");
        assertLine(legacy, 67, "SteamCracking", "gt.recipe.steamcracking", "new RecipeMap");
        assertLine(legacy, 68, "CatalyticCracking", "gt.recipe.catalyticcracking", "new RecipeMap");

        String modern = Files.readString(
            root.resolve("core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"),
            StandardCharsets.UTF_8
        );
        assertConstant(modern, "AUTOCRAFTER", "autocrafter");
        assertConstant(modern, "DISTILLATION_TOWER", "distillation_tower");
        assertConstant(modern, "CRYO_DISTILLATION_TOWER", "cryo_distillation_tower");
        assertConstant(modern, "STEAM_CRACKING", "steam_cracking");
        assertConstant(modern, "CATALYTIC_CRACKING", "catalytic_cracking");
        assertFalse(modern.contains("DID_YOU_KNOW"));
        assertFalse(modern.contains("RecipeMapId.gt6Modern(\"other\")"));
    }

    @Test
    void t127eMachineCatalogOwnsOnlyTheFiveEstablishedSymbols() throws IOException {
        JsonObject catalog = load(repoRoot().resolve("migration/generated/machine-catalog.json"));
        Map<String, Integer> counts = new HashMap<>();
        for (var element : catalog.getAsJsonArray("machineDefinitions")) {
            String recipeMap = element.getAsJsonObject().get("recipeMap").getAsString();
            if (!recipeMap.isBlank()) {
                counts.merge(recipeMap, 1, Integer::sum);
            }
        }
        assertEquals(5, counts.get("Autocrafter"));
        assertEquals(1, counts.get("DistillationTower"));
        assertEquals(1, counts.get("CryoDistillationTower"));
        assertEquals(4, counts.get("SteamCracking"));
        assertEquals(4, counts.get("CatalyticCracking"));
        assertFalse(counts.containsKey("DidYouKnow"));
        assertFalse(counts.containsKey("Other"));
    }

    private static JsonObject resolution(Path root) throws IOException {
        return load(root.resolve("migration/resolutions/034-t128-rm-maps-towers.json"));
    }

    private static Set<String> inventoryKeys(JsonObject inventory) {
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        for (var element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            if (SOURCE_PATH.equals(source.get("path").getAsString())
                && SCOPE_LINES.contains(source.get("line").getAsInt())) {
                keys.add(entry.get("entryKey").getAsString());
            }
        }
        assertEquals(6, keys.size());
        return keys;
    }

    private static Map<Integer, JsonObject> scopedLedgerRows(JsonObject ledger) {
        Map<Integer, JsonObject> rows = new HashMap<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.get("sourceLine").getAsInt();
            if (SOURCE_PATH.equals(entry.get("sourcePath").getAsString())
                && SCOPE_LINES.contains(line)) {
                rows.put(line, entry);
            }
        }
        return rows;
    }

    private static int lineForKey(String key) {
        return KEY_BY_LINE.entrySet().stream()
            .filter(entry -> entry.getValue().equals(key))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElseThrow();
    }

    private static void assertLine(List<String> lines, int oneBasedLine, String... fragments) {
        String line = lines.get(oneBasedLine - 1);
        for (String fragment : fragments) {
            assertTrue(line.contains(fragment), "line " + oneBasedLine + " missing " + fragment);
        }
    }

    private static void assertConstant(String source, String constant, String path) {
        assertTrue(source.contains(
            "public static final RecipeMapId " + constant
                + " = RecipeMapId.gt6Modern(\"" + path + "\");"
        ));
    }

    private static Set<Integer> integers(JsonArray values) {
        LinkedHashSet<Integer> result = new LinkedHashSet<>();
        values.forEach(value -> result.add(value.getAsInt()));
        return result;
    }

    private static Set<String> strings(JsonArray values) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        values.forEach(value -> result.add(value.getAsString()));
        return result;
    }

    private static List<String> stringsInOrder(JsonArray values) {
        return values.asList().stream().map(value -> value.getAsString()).toList();
    }

    private static JsonObject load(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
