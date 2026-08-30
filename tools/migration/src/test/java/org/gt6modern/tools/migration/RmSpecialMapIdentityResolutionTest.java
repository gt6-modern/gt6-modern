// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Locks the fail-closed T128 identity adjudication for the RM.java special slice. */
class RmSpecialMapIdentityResolutionTest {
    private static final String SOURCE_PATH = "src/main/java/gregapi/data/RM.java";
    private static final Set<Integer> ASSIGNED_LINES = Set.of(
        137, 138, 142, 143, 146, 153, 154, 157, 158, 159, 160
    );
    private static final Map<String, String> TERMINAL_TARGETS = Map.of(
        "recipes/gt.recipe.scannervisuals-0989ac153ae34029",
        "gt6modern:scanner_visuals",
        "recipes/gt.recipe.scannermolecular-024b26443350d7df",
        "gt6modern:scanner_molecular",
        "recipes/gt.recipe.fusionreactor-8770b80b5bf986d7",
        "gt6modern:fusion",
        "recipes/gt.recipe.bedrockorelist-b91fba033decbd2e",
        "gt6modern:bedrock_ore_list"
    );

    @Test
    void inventoryLocksExactlyTheElevenAssignedLegacyRows() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Map<Integer, String> keysByLine = new HashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (!SOURCE_PATH.equals(source.get("path").getAsString()) || !ASSIGNED_LINES.contains(line)) {
                continue;
            }
            assertEquals("UNREVIEWED", entry.get("reviewState").getAsString());
            assertFalse(keysByLine.containsKey(line), "duplicate assigned RM.java source line " + line);
            keysByLine.put(line, entry.get("entryKey").getAsString());
        }

        assertEquals(ASSIGNED_LINES, keysByLine.keySet());
        assertEquals("recipes/gt.recipe.hammer-7753f0cac13f16f6", keysByLine.get(137));
        assertEquals("recipes/gt.recipe.chisel-0c2e80d5f31294ad", keysByLine.get(138));
        assertEquals("recipes/gt.recipe.scannervisuals-0989ac153ae34029", keysByLine.get(142));
        assertEquals("recipes/gt.recipe.scannermolecular-024b26443350d7df", keysByLine.get(143));
        assertEquals("recipes/gt.recipe.fusionreactor-8770b80b5bf986d7", keysByLine.get(146));
        assertEquals("recipes/gt.recipe.bedrockorelist-b91fba033decbd2e", keysByLine.get(153));
        assertEquals("recipes/gt.recipe.byproductlist-88712eaf86033e8a", keysByLine.get(154));
        assertEquals("recipes/gt.recipe.blastfurnace-1579d4b3d2e20b29", keysByLine.get(157));
        assertEquals("recipes/gt.recipe.vacuumfreezer-20233855c1a903cb", keysByLine.get(158));
        assertEquals("recipes/gt.recipe.assembler-c7d3dd7f318f0034", keysByLine.get(159));
        assertEquals("recipes/gt.recipe.cncmachine-cbc4b25602b7fd62", keysByLine.get(160));
    }

    @Test
    void starterMapVocabularyProvesOnlyFourIdentityReplacements() throws IOException {
        Map<String, String> constants = starterRecipeMapConstants();
        assertEquals("gt6modern:scanner_visuals", constants.get("SCANNER_VISUALS"));
        assertEquals("gt6modern:scanner_molecular", constants.get("SCANNER_MOLECULAR"));
        assertEquals("gt6modern:fusion", constants.get("FUSION"));
        assertEquals("gt6modern:bedrock_ore_list", constants.get("BEDROCK_ORE_LIST"));

        assertEquals("gt6modern:freezer", constants.get("FREEZER"));
        assertFalse(constants.containsKey("VACUUM_FREEZER"), "Freezer must not stand in for VacuumFreezer");
        assertFalse(constants.containsKey("HAMMER"));
        assertFalse(constants.containsKey("CHISEL"));
        assertFalse(constants.containsKey("BY_PRODUCT_LIST"));
        assertFalse(constants.containsKey("BLAST_FURNACE"));
        assertFalse(constants.containsKey("ASSEMBLER"));
        assertFalse(constants.containsKey("CNC"));
    }

    @Test
    void resolution029ContainsExactlyTheFourProvenTargets() throws IOException {
        JsonObject resolution = load("migration/resolutions/029-t128-rm-maps-special.json");
        assertEquals("029-t128-rm-maps-special", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals(0, resolution.get("runtimeReadyCount").getAsInt());

        Map<String, String> actual = new HashMap<>();
        for (JsonElement element : resolution.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(TERMINAL_TARGETS.containsKey(key), key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertEquals("D075", entry.get("decision").getAsString(), key);
            assertTrue(entry.get("evidence").getAsString().contains("identity"), key);
            assertFalse(entry.get("evidence").getAsString().contains("runtime behavior is migrated"), key);
            assertTrue(entry.getAsJsonArray("testEvidence").asList().stream()
                .map(JsonElement::getAsString)
                .anyMatch("RmSpecialMapIdentityResolutionTest"::equals));
            assertFalse(actual.containsKey(key), "duplicate resolution key " + key);
            actual.put(key, entry.get("target").getAsString());
        }
        assertEquals(TERMINAL_TARGETS, actual);
    }

    @Test
    void generatedLedgerLeavesTheOtherSevenRowsUnreviewed() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, Integer> counts = new HashMap<>();
        Set<String> changedKeys = new HashSet<>();
        int assigned = 0;
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!SOURCE_PATH.equals(entry.get("sourcePath").getAsString())
                    || !ASSIGNED_LINES.contains(entry.get("sourceLine").getAsInt())) {
                continue;
            }
            assigned++;
            String state = entry.get("resolution").getAsString();
            counts.merge(state, 1, Integer::sum);
            if (!state.equals("UNREVIEWED")) {
                String key = entry.get("sourceEntryKey").getAsString();
                changedKeys.add(key);
                assertEquals(TERMINAL_TARGETS.get(key), entry.get("target").getAsString());
                assertEquals("029-t128-rm-maps-special", entry.get("reviewSource").getAsString());
            }
        }

        assertEquals(11, assigned);
        assertEquals(Map.of("MODERN_REPLACEMENT", 4, "UNREVIEWED", 7), counts);
        assertEquals(TERMINAL_TARGETS.keySet(), changedKeys);
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path file = repoRoot().resolve(relativePath);
        assertNotNull(file);
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Map<String, String> starterRecipeMapConstants() throws IOException {
        String source = Files.readString(repoRoot().resolve(
            "core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"
        ), StandardCharsets.UTF_8);
        Pattern declaration = Pattern.compile(
            "public static final RecipeMapId\\s+([A-Z_]+)\\s*=\\s*"
                + "RecipeMapId\\.gt6Modern\\(\"([^\"]+)\"\\);"
        );
        Matcher matcher = declaration.matcher(source);
        Map<String, String> constants = new HashMap<>();
        while (matcher.find()) {
            assertFalse(constants.containsKey(matcher.group(1)), matcher.group(1));
            constants.put(matcher.group(1), "gt6modern:" + matcher.group(2));
        }
        assertFalse(constants.isEmpty());
        return constants;
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
