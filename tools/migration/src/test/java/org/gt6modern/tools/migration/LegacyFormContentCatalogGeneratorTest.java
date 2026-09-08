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
import org.junit.jupiter.api.io.TempDir;

class LegacyFormContentCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";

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
        assertEquals(125_005, summary.get("materialFormVariantCount").getAsInt());
        assertEquals(14, summary.get("reviewedVariantAdditionCount").getAsInt());
        assertEquals(1_397, summary.get("standaloneItemCount").getAsInt());
        assertEquals(101, summary.get("standaloneBlockCount").getAsInt());
        String resource = first.files().get(
            "core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv"
        );
        assertTrue(resource.startsWith("schemaVersion\t1\n"));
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
    }

    @Test
    void reviewedVariantFileRequiresApprovalCommitAndUniquePairs(@TempDir Path temp)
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
