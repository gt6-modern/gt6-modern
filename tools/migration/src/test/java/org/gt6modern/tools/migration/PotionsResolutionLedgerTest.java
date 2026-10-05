// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * T127H dedicated Potions sub-batch under T128 source-audit coordination:
 * locks the exact 30 Mixer + 69 Fermenter source-line slice while leaving the
 * optional Poison row and every item-to-fluid Distillery row unreviewed.
 * D085 supplies the ownership boundary, not generic T128 runtime authorization.
 */
class PotionsResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java";
    private static final String LEGACY_SOURCE =
        "legacy-reference/" + SOURCE_PATH;
    // D165 blob contract (issue #355): pins the blob content of the source at
    // the legacy_reference_commit, not the working-tree checkout bytes.
    private static final String SOURCE_SHA256 =
        "3106f6540626f1531d988f9b9f03a44a5601ea486c91b6c0a09e3331b9b9a891";
    private static final Pattern HEADER = Pattern.compile(
        "addRecipe[01][(]T,\\s*(\\d+),\\s*(\\d+)"
    );
    private static final Pattern FLUID = Pattern.compile(
        "FL[.](\\w+)\\s*[.]make[(](\\d+)[)]"
    );

    @Test
    void reviewedRowsMatchEverySourceLineField() throws Exception {
        Path root = root();
        List<String> lines = Files.readAllLines(root.resolve(LEGACY_SOURCE), StandardCharsets.UTF_8);
        assertEquals(SOURCE_SHA256,
            BlobDigestTestSupport.legacyBlobSha256(root, SOURCE_PATH));

        Map<Integer, JsonObject> ledgerByLine = entries(load(
            root, "migration/generated/semantic-coverage-ledger.json"
        )).stream()
            .filter(entry -> SOURCE_PATH.equals(entry.get("sourcePath").getAsString()))
            .collect(Collectors.toMap(
                entry -> entry.get("sourceLine").getAsInt(),
                Function.identity()
            ));
        Map<String, JsonObject> recipes = byKey(entries(load(
            root, "migration/reviewed/batch-006-potions-fluids.json"
        ), "fluidRecipes"));
        Map<String, JsonObject> resolutions = byKey(entries(load(
            root, "migration/resolutions/017-t128-recipes-potions.json"
        )));
        Map<String, JsonObject> audit = byKey(entries(load(
            root, "migration/audits/017-t128-recipes-potions-audit.json"
        )));
        Map<String, String> aliases = fluidAliases(load(
            root, "migration/generated/fluid-catalog.json"
        ));
        JsonObject reviewedBatch = load(
            root, "migration/reviewed/batch-006-potions-fluids.json"
        );
        assertTrue(reviewedBatch.getAsJsonObject("fluidResolution")
            .get("basis").getAsString().contains("accepted D128"));

        Set<Integer> migratedLines = new HashSet<>();
        for (int line = 325; line <= 354; line++) {
            migratedLines.add(line);
        }
        for (int line = 357; line <= 426; line++) {
            if (line != 402) {
                migratedLines.add(line);
            }
        }
        assertEquals(99, migratedLines.size());

        for (int lineNumber : migratedLines) {
            JsonObject inventory = ledgerByLine.get(lineNumber);
            assertNotNull(inventory, "missing inventory line " + lineNumber);
            String key = inventory.get("sourceEntryKey").getAsString();
            JsonObject recipe = recipes.get(key);
            assertNotNull(recipe, "missing reviewed recipe for " + key);
            JsonObject resolution = resolutions.get(key);
            assertNotNull(resolution, "missing resolution for " + key);
            JsonObject auditEntry = audit.get(key);
            assertNotNull(auditEntry, "missing audit for " + key);

            String source = lines.get(lineNumber - 1);
            Matcher header = HEADER.matcher(source);
            assertTrue(header.find(), source);
            List<LegacyFluid> fluids = fluidUses(source);
            boolean mixer = lineNumber <= 354;
            String expectedMap = mixer ? "mixer" : "fermenter";
            int selector = mixer ? 0 : selector(source);
            assertEquals(16, Integer.parseInt(header.group(1)), source);
            assertEquals(16, recipe.get("energyUnitsPerTick").getAsInt(), key);
            assertEquals(mixer ? "electricity" : "heat",
                recipe.get("energyType").getAsString(), key);
            assertEquals(Integer.parseInt(header.group(2)),
                recipe.get("durationTicks").getAsInt(), key);
            assertEquals(expectedMap, recipe.get("recipeMap").getAsString(), key);
            assertEquals(selector, recipe.get("selector").getAsInt(), key);

            String expectedId;
            if (mixer) {
                assertEquals(3, fluids.size(), source);
                assertVolume(recipe.getAsJsonArray("fluidInputs"), 0, aliases, fluids.get(0));
                assertVolume(recipe.getAsJsonArray("fluidInputs"), 1, aliases, fluids.get(1));
                assertVolume(recipe.getAsJsonArray("fluidOutputs"), 0, aliases, fluids.get(2));
                expectedId = "mixer/" + fluidPath(aliases.get(fluids.get(2).alias()));
            } else {
                assertEquals(2, fluids.size(), source);
                assertVolume(recipe.getAsJsonArray("fluidInputs"), 0, aliases, fluids.get(0));
                assertVolume(recipe.getAsJsonArray("fluidOutputs"), 0, aliases, fluids.get(1));
                expectedId = "fermenter/" + fluidPath(aliases.get(fluids.get(0).alias()))
                    + "_to_" + fluidPath(aliases.get(fluids.get(1).alias()));
            }
            assertEquals(expectedId, recipe.get("modernId").getAsString(), key);
            assertEquals("MIGRATED", resolution.get("resolution").getAsString(), key);
            assertEquals(mixer ? "T128-RCP-SRC-POTIONS/proven-fluid-only-slice" : "D128",
                resolution.get("decision").getAsString(), key);
            assertEquals("gt6modern:fluid_processing_recipes/" + expectedId,
                resolution.get("target").getAsString(), key);
            if (!mixer) {
                assertTrue(resolution.get("evidence").getAsString().contains("16 HU/t"), key);
            }
            assertEquals("MIGRATED", auditEntry.get("disposition").getAsString(), key);
            assertEquals(expectedId, auditEntry.get("modernId").getAsString(), key);
            assertTrue(auditEntry.getAsJsonArray("blockers").isEmpty(), key);
        }
        assertEquals(99, recipes.size());
        assertEquals(99, resolutions.size());
    }

    @Test
    void auditKeepsAll253UnexpressibleRowsUnreviewed() throws Exception {
        Path root = root();
        List<JsonObject> ledger = entries(load(
            root, "migration/generated/semantic-coverage-ledger.json"
        )).stream().filter(entry ->
            SOURCE_PATH.equals(entry.get("sourcePath").getAsString())
        ).toList();
        List<JsonObject> audit = entries(load(
            root, "migration/audits/017-t128-recipes-potions-audit.json"
        ));
        List<JsonObject> recipes = entries(load(
            root, "migration/reviewed/batch-006-potions-fluids.json"
        ), "fluidRecipes");
        List<JsonObject> resolutions = entries(load(
            root, "migration/resolutions/017-t128-recipes-potions.json"
        ));

        assertEquals(352, ledger.size());
        assertEquals(352, audit.size());
        assertEquals(99, count(ledger, "resolution", "MIGRATED"));
        assertEquals(253, count(ledger, "resolution", "UNREVIEWED"));
        assertEquals(99, count(audit, "disposition", "MIGRATED"));
        assertEquals(1, count(audit, "disposition", "UNREVIEWED_OPTIONAL_EXTERNAL_FLUID"));
        assertEquals(16, count(audit, "disposition", "UNREVIEWED_ITEM_TO_FLUID_STATIC"));
        assertEquals(236, count(audit, "disposition", "UNREVIEWED_ITEM_TO_FLUID_DYNAMIC"));

        Set<String> ledgerKeys = keys(ledger);
        Set<String> auditKeys = keys(audit);
        Set<String> recipeKeys = keys(recipes);
        Set<String> resolutionKeys = keys(resolutions);
        assertEquals(ledgerKeys, auditKeys);
        assertEquals(recipeKeys, resolutionKeys);
        assertEquals(recipeKeys, audit.stream()
            .filter(entry -> "MIGRATED".equals(entry.get("disposition").getAsString()))
            .map(entry -> entry.get("sourceEntryKey").getAsString())
            .collect(Collectors.toSet()));

        JsonObject poison = audit.stream()
            .filter(entry -> entry.get("sourceLine").getAsInt() == 402)
            .findFirst().orElseThrow();
        assertEquals("UNREVIEWED_OPTIONAL_EXTERNAL_FLUID",
            poison.get("disposition").getAsString());
        assertTrue(poison.getAsJsonArray("blockers").toString()
            .contains("FL_POISON_ABSENT_FROM_T127C_OWNED_FLUID_CATALOG"));
        assertFalse(fluidAliases(load(root, "migration/generated/fluid-catalog.json"))
            .containsKey("Poison"));

        JsonObject catalog = load(root, "migration/generated/recipe-catalog.json");
        long distilleryCount = entries(catalog, "recipeCalls").stream()
            .filter(entry -> LEGACY_SOURCE.equals(
                entry.getAsJsonObject("source").get("path").getAsString()
            ))
            .filter(entry -> "RM.Distillery".equals(entry.get("receiver").getAsString()))
            .count();
        assertEquals(252, distilleryCount);
        assertEquals(252, audit.stream()
            .filter(entry -> "RM.Distillery".equals(entry.get("receiver").getAsString()))
            .filter(entry -> entry.get("disposition").getAsString().startsWith("UNREVIEWED_"))
            .count());

        String stSource = Files.readString(
            root.resolve("legacy-reference/src/main/java/gregapi/util/ST.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(stSource.contains(
            "return IL.Circuit_Selector.getWithDamage(0, aNumber);"
        ));
    }

    private static int selector(String source) {
        assertTrue(source.contains("ST.tag(0)"), source);
        return 0;
    }

    private static List<LegacyFluid> fluidUses(String source) {
        List<LegacyFluid> result = new ArrayList<>();
        Matcher matcher = FLUID.matcher(source);
        while (matcher.find()) {
            result.add(new LegacyFluid(matcher.group(1), Integer.parseInt(matcher.group(2))));
        }
        return result;
    }

    private static void assertVolume(
        JsonArray volumes, int index, Map<String, String> aliases, LegacyFluid expected
    ) {
        JsonObject actual = volumes.get(index).getAsJsonObject();
        assertNotNull(aliases.get(expected.alias()), expected.alias());
        assertEquals(aliases.get(expected.alias()), actual.get("fluid").getAsString());
        assertEquals(expected.amountMb(), actual.get("amountMb").getAsInt());
    }

    private static Map<String, String> fluidAliases(JsonObject catalog) {
        Map<String, String> result = new HashMap<>();
        for (var element : catalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            for (var alias : fluid.getAsJsonArray("legacyAliasLabels")) {
                assertEquals(null, result.put(alias.getAsString(), fluid.get("id").getAsString()),
                    alias.getAsString());
            }
        }
        return result;
    }

    private static Map<String, JsonObject> byKey(List<JsonObject> entries) {
        return entries.stream().collect(Collectors.toMap(
            entry -> entry.get("sourceEntryKey").getAsString(),
            Function.identity()
        ));
    }

    private static Set<String> keys(List<JsonObject> entries) {
        return entries.stream()
            .map(entry -> entry.get("sourceEntryKey").getAsString())
            .collect(Collectors.toSet());
    }

    private static long count(List<JsonObject> entries, String field, String value) {
        return entries.stream()
            .filter(entry -> value.equals(entry.get(field).getAsString()))
            .count();
    }

    private static List<JsonObject> entries(JsonObject object) {
        return entries(object, "entries");
    }

    private static List<JsonObject> entries(JsonObject object, String field) {
        List<JsonObject> result = new ArrayList<>();
        object.getAsJsonArray(field).forEach(element -> result.add(element.getAsJsonObject()));
        return result;
    }

    private static JsonObject load(Path root, String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            root.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
        return HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))
        );
    }

    private static String fluidPath(String id) {
        assertTrue(id.startsWith("gt6modern:"), id);
        return id.substring("gt6modern:".length());
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private record LegacyFluid(String alias, int amountMb) {}
}
