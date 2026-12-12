// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class LegacyFormContentCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";

    @Test
    void advancedManufacturingAddsOnlySourceBackedRedstoneAlloyGemPlates() throws IOException {
        var files = LegacyFormContentCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot"))).files();
        var catalog = JsonParser.parseString(files.get("migration/generated/form-item-block-catalog.json")).getAsJsonObject();
        var additions = catalog.getAsJsonArray("reviewedVariantAdditions");
        var forms = new java.util.HashSet<String>();
        for (var element : additions) {
            var addition = element.getAsJsonObject();
            if (!addition.get("batchId").getAsString().equals("b02-advanced-redstone-alloy-boule")) continue;
            assertEquals("gt6modern:redstone_alloy", addition.get("materialId").getAsString());
            assertTrue(addition.get("reason").getAsString().contains("OP.java L616"));
            forms.add(addition.get("formPath").getAsString());
        }
        assertEquals(java.util.Set.of("plate_gem", "plate_gem_tiny"), forms);
    }

    @Test
    void completeCatalogIsDeterministicAndCapabilityDerived() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyFormContentCatalogGenerator.generate(root);
        var second = LegacyFormContentCatalogGenerator.generate(root);

        assertEquals(first.files(), second.files());
        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/form-item-block-summary.json"
        )).getAsJsonObject();
        assertEquals(452, summary.get("formDefinitionCount").getAsInt());
        assertEquals(326, summary.get("activeFormCount").getAsInt());
        assertEquals(78_684, summary.get("materialFormVariantCount").getAsInt());
        assertEquals(29, summary.get("reviewedVariantAdditionCount").getAsInt());
        assertEquals(1_397, summary.get("standaloneItemCount").getAsInt());
        assertEquals(111, summary.get("standaloneBlockCount").getAsInt());
        String resource = first.files().get(
            "core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv"
        );
        assertTrue(resource.startsWith("schemaVersion\t2\n"));
        assertTrue(resource.contains("\nVARIANTS\t"));
        // Set iteration order can differ between JVMs even when two in-process generations agree.
        resource.lines().filter(line -> line.startsWith("FORM\t")).forEach(line -> {
            String encoded = line.split("\t", -1)[11];
            String tags = encoded.equals("-") ? "" : new String(java.util.Base64.getUrlDecoder().decode(encoded),
                java.nio.charset.StandardCharsets.UTF_8);
            var actual = java.util.Arrays.asList(tags.split("\u001f"));
            assertEquals(actual.stream().sorted().toList(), actual, "Serialized form tags must have canonical order");
        });
        assertFalse(resource.lines().anyMatch(line -> line.endsWith("\t")));
        assertTrue(first.files().get("migration/generated/form-item-block-catalog.json")
            .contains("no registry Cartesian product"));
        assertTrue(first.files().get("migration/generated/form-item-block-catalog.json")
            .contains("T127G_W_F1_WORLDGEN"));
        assertTrue(first.files().get("migration/generated/form-item-block-catalog.json")
            .contains("WorldgenRocks.java L63"));
        assertTrue(first.files().get("migration/generated/form-item-block-catalog.json")
            .contains("narrowly reviewed call-site additions"));
        JsonObject catalog = JsonParser.parseString(first.files().get(
            "migration/generated/form-item-block-catalog.json")).getAsJsonObject();
        var conveyors = new java.util.HashMap<String, JsonObject>();
        catalog.getAsJsonArray("standaloneItems").forEach(element -> {
            JsonObject item = element.getAsJsonObject();
            String id = item.get("registryId").getAsString();
            if (id.matches("gt6modern:standalone_multi_item_technological_1204[0-9]")) conveyors.put(id, item);
        });
        assertEquals(10, conveyors.size());
        // Literal source oracle, independent of the production name-expansion code.
        for (String row : java.util.List.of("12040:ULV", "12041:LV", "12042:MV", "12043:HV", "12044:EV",
                "12045:IV", "12046:LuV", "12047:ZPM", "12048:UV", "12049:PUV1")) {
            String[] source = row.split(":");
            JsonObject item = conveyors.get("gt6modern:standalone_multi_item_technological_" + source[0]);
            assertEquals("Compact Electric Conveyor (" + source[1] + ")", item.get("enUs").getAsString());
            assertEquals("紧凑型电动输送带（" + source[1] + "）", item.get("zhCn").getAsString());
            assertEquals(64, item.get("stackSize").getAsInt());
            assertEquals("MultiItemTechnological:" + source[0], item.get("legacyIdentity").getAsString());
        }
        var pumps = new java.util.HashMap<String, JsonObject>();
        catalog.getAsJsonArray("standaloneItems").forEach(element -> {
            JsonObject item = element.getAsJsonObject();
            String id = item.get("registryId").getAsString();
            if (id.matches("gt6modern:standalone_multi_item_technological_1202[0-9]")) pumps.put(id, item);
        });
        assertEquals(10, pumps.size());
        // Literal source oracle, independent of the production name-expansion code.
        for (String row : java.util.List.of("12020:ULV", "12021:LV", "12022:MV", "12023:HV", "12024:EV",
                "12025:IV", "12026:LuV", "12027:ZPM", "12028:UV", "12029:PUV1")) {
            String[] source = row.split(":");
            JsonObject item = pumps.get("gt6modern:standalone_multi_item_technological_" + source[0]);
            assertEquals("Compact Electric Pump (" + source[1] + ")", item.get("enUs").getAsString());
            assertEquals("紧凑型电动泵（" + source[1] + "）", item.get("zhCn").getAsString());
            assertEquals(64, item.get("stackSize").getAsInt());
            assertEquals("MultiItemTechnological:" + source[0], item.get("legacyIdentity").getAsString());
        }
    }

    @Test
    void reviewedVariantFileRequiresApprovalCommitAndUniquePairs(@TempDir(cleanup = CleanupMode.NEVER) Path temp)
            throws IOException {
        Path review = temp.resolve("review.json");
        String approved = """
            {
              "schemaVersion": 1,
              "legacyCommit": "%s",
              "reviewStatus": "APPROVED_FOR_RUNTIME",
              "additions": [
                {
                  "batchId": "test-batch",
                  "materialId": "gt6modern:meteoric_iron",
                  "formPath": "ore_raw",
                  "obtainability": "TEST",
                  "reason": "reviewed test reason"
                }
              ]
            }
            """.formatted(LEGACY_COMMIT);
        Files.writeString(review, approved);
        assertEquals(
            1,
            LegacyFormContentCatalogGenerator.validateReviewedVariantAdditions(
                review,
                LEGACY_COMMIT
            )
        );

        Files.writeString(review, approved.replace(
            "APPROVED_FOR_RUNTIME",
            "PENDING"
        ));
        assertThrows(
            IllegalArgumentException.class,
            () -> LegacyFormContentCatalogGenerator.validateReviewedVariantAdditions(
                review,
                LEGACY_COMMIT
            )
        );

        Files.writeString(review, approved.replace(LEGACY_COMMIT, "wrong-commit"));
        assertThrows(
            IllegalArgumentException.class,
            () -> LegacyFormContentCatalogGenerator.validateReviewedVariantAdditions(
                review,
                LEGACY_COMMIT
            )
        );

        String duplicate = approved.replace(
            "    }\n  ]",
            "    },\n    {\n"
                + "      \"batchId\": \"duplicate\",\n"
                + "      \"materialId\": \"gt6modern:meteoric_iron\",\n"
                + "      \"formPath\": \"ore_raw\",\n"
                + "      \"obtainability\": \"TEST\",\n"
                + "      \"reason\": \"duplicate test reason\"\n"
                + "    }\n  ]"
        );
        Files.writeString(review, duplicate);
        assertThrows(
            IllegalArgumentException.class,
            () -> LegacyFormContentCatalogGenerator.validateReviewedVariantAdditions(
                review,
                LEGACY_COMMIT
            )
        );
    }
}