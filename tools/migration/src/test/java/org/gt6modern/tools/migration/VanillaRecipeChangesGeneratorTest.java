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
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127F batch E: locks the machine-readable vanilla recipe changes manifest
 * ({@code migration/generated/vanilla-recipe-changes.json}) produced by
 * {@link VanillaRecipeChangesGenerator} from the pinned legacy loaders.
 *
 * <p>Schema invariants: three categories (delete / modify / add), globally
 * unique change ids, modify entries always carry DEL_OTHER* flags, every
 * mapped vanilla id is a well-formed {@code minecraft:} identifier, and the
 * manifest carries the D083/D084 policy notes instead of any runtime
 * rewriting.</p>
 */
class VanillaRecipeChangesGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void fullManifestGenerationIsDeterministic() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        VanillaRecipeChangesGenerator.GeneratedFiles first =
            VanillaRecipeChangesGenerator.generate(root);
        VanillaRecipeChangesGenerator.GeneratedFiles second =
            VanillaRecipeChangesGenerator.generate(root);
        assertEquals(first.files(), second.files());
        // Regression guard (PR #6 review warning 1): tracked files are LF-only
        // regardless of OS defaults (CONVENTIONS 8.5, .gitattributes *.json eol=lf),
        // so generated content must never embed the platform line separator.
        first.files().forEach((path, content) -> assertFalse(
            content.contains("\r"),
            path + " must use LF only, found CR (System.lineSeparator leak)"));
        // The tracked files on disk are exactly what a fresh run produces.
        first.verifyAgainst(root);
    }

    @Test
    void schemaInvariantsHold() throws IOException {
        JsonObject manifest = loadManifest();
        assertEquals(1, manifest.get("schemaVersion").getAsInt());
        assertEquals("VanillaRecipeChangesGenerator", manifest.get("generatedBy").getAsString());
        assertEquals(
            "3703e40308c8c030763fd6297dea8b210d2a77b1",
            manifest.get("legacyCommit").getAsString()
        );

        JsonObject changes = manifest.getAsJsonObject("changes");
        JsonArray deletes = changes.getAsJsonArray("delete");
        JsonArray modifies = changes.getAsJsonArray("modify");
        JsonArray adds = changes.getAsJsonArray("add");
        assertFalse(deletes.isEmpty());
        assertFalse(modifies.isEmpty());
        assertFalse(adds.isEmpty());

        JsonObject counts = manifest.getAsJsonObject("categoryCounts");
        assertEquals(deletes.size(), counts.get("delete").getAsInt());
        assertEquals(modifies.size(), counts.get("modify").getAsInt());
        assertEquals(adds.size(), counts.get("add").getAsInt());

        Set<String> changeIds = new HashSet<>();
        for (var element : deletes) {
            JsonObject entry = element.getAsJsonObject();
            assertTrue(changeIds.add(entry.get("changeId").getAsString()));
            assertTrue(entry.get("legacyFile").getAsString().startsWith("legacy-reference/"));
            assertTrue(entry.get("legacyLine").getAsInt() > 0);
            assertFalse(entry.getAsJsonArray("grid").isEmpty());
        }
        for (var element : modifies) {
            JsonObject entry = element.getAsJsonObject();
            assertTrue(changeIds.add(entry.get("changeId").getAsString()));
            assertEquals("modify", entry.get("changeKind").getAsString());
            assertTrue(
                entry.get("outputText").getAsString().contains("ST.make(")
                    || entry.has("unmappedLegacyItem"),
                "modify outputs are vanilla items or captured CR.remove outputs: "
                    + entry.get("changeId").getAsString());
            assertFalse(entry.getAsJsonArray("deleteFlags").isEmpty(),
                "modify entries replace vanilla recipes: " + entry.get("changeId"));
        }
        for (var element : adds) {
            JsonObject entry = element.getAsJsonObject();
            assertTrue(changeIds.add(entry.get("changeId").getAsString()));
            assertEquals("add", entry.get("changeKind").getAsString());
            assertTrue(entry.getAsJsonArray("deleteFlags").isEmpty());
        }

        // Locked batch E totals (regenerating changes these only when the
        // pinned legacy tree changes, which is itself a tracked input).
        assertEquals(82, deletes.size());
        assertEquals(38, modifies.size());
        assertEquals(91, adds.size());
        assertEquals(336, manifest.get("outOfScopeGtOutputCraftingCalls").getAsInt());
    }

    @Test
    void vanillaIdsAreWellFormedAndAnchored() throws IOException {
        JsonObject manifest = loadManifest();
        JsonObject changes = manifest.getAsJsonObject("changes");
        int mappedItems = 0;
        int anchoredRecipeIds = 0;
        for (String category : java.util.List.of("delete", "modify", "add")) {
            for (var element : changes.getAsJsonArray(category)) {
                JsonObject entry = element.getAsJsonObject();
                for (var id : entry.getAsJsonArray("inferredVanillaRecipeIds")) {
                    assertTrue(id.getAsString().matches("minecraft:[a-z0-9_/.]+"),
                        id.getAsString());
                    anchoredRecipeIds++;
                }
                if (entry.has("vanillaItems")) {
                    for (var item : entry.getAsJsonArray("vanillaItems")) {
                        String value = item.getAsString();
                        assertTrue(value.matches("minecraft:[a-z0-9_/.]+")
                                || value.startsWith("unmapped:"),
                            "grid items map or keep their legacy token: " + value);
                    }
                }
                if (entry.has("outputVanillaItem")) {
                    String item = entry.get("outputVanillaItem").getAsString();
                    assertTrue(item.matches("minecraft:[a-z0-9_/.]+"), item);
                    mappedItems++;
                }
            }
        }
        assertTrue(mappedItems > 60, "most vanilla-output rows map to 1.21.1 ids");
        assertTrue(anchoredRecipeIds >= 16, "common replacements carry recipe-id anchors");
    }

    @Test
    void spotChecksMatchThePinnedLegacyCalls() throws IOException {
        JsonObject manifest = loadManifest();
        JsonObject changes = manifest.getAsJsonObject("changes");
        // Loader_Recipes_Vanilla.java L43: CR.remove(reeds) — the sugar cane
        // grid deletion (legacy Items.reeds -> minecraft:sugar_cane).
        JsonObject reeds = entryOf(changes.getAsJsonArray("delete"), "delete/loader_recipes_vanilla.java/43");
        assertTrue(reeds.getAsJsonArray("vanillaItems").toString().contains("minecraft:sugar_cane"));
        // L79: bucket replacement carries the DEL_OTHER_SHAPED_RECIPES flag
        // and the vanilla bucket recipe-id anchor.
        JsonObject bucket = entryOf(changes.getAsJsonArray("modify"), "shaped/loader_recipes_vanilla.java/79");
        assertEquals("minecraft:bucket", bucket.get("outputVanillaItem").getAsString());
        assertTrue(bucket.getAsJsonArray("inferredVanillaRecipeIds").toString()
            .contains("minecraft:bucket"));
        assertTrue(bucket.getAsJsonArray("deleteFlags").toString().contains("DEL_OTHER_SHAPED_RECIPES"));
        // Dynamic replacement outputs (tStack from CR.remove) stay explicit.
        JsonObject plate = entryOf(changes.getAsJsonArray("modify"), "shaped/loader_recipes_vanilla.java/91");
        assertTrue(plate.has("unmappedLegacyItem"));
    }

    @Test
    void policyNotesRecordD083AndD084() throws IOException {
        JsonObject manifest = loadManifest();
        assertTrue(manifest.get("scopeNote").getAsString().contains("D084"));
        assertTrue(manifest.get("scopeNote").getAsString().contains("D083"));
        String furnace = manifest.get("furnaceMirrorPolicy").getAsString();
        assertTrue(furnace.contains("Listener_Furnace_Smelting"));
        assertTrue(furnace.contains("D083"));
        assertEquals(
            "Loader_Recipes_Vanilla.java",
            manifest.getAsJsonObject("callsPerFile").keySet().stream()
                .max((a, b) -> Integer.compare(
                    manifest.getAsJsonObject("callsPerFile").get(a).getAsInt(),
                    manifest.getAsJsonObject("callsPerFile").get(b).getAsInt()))
                .orElseThrow()
        );
    }

    private static JsonObject entryOf(JsonArray array, String changeId) {
        for (var element : array) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("changeId").getAsString().equals(changeId)) {
                return entry;
            }
        }
        throw new AssertionError("No manifest entry " + changeId);
    }

    private static JsonObject loadManifest() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        assertNotNull(root);
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/vanilla-recipe-changes.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
