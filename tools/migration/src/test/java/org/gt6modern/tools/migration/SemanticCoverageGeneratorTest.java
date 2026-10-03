// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SemanticCoverageGeneratorTest {
    private static final String COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";

    @TempDir
    Path temporaryDirectory;

    @Test
    void unresolvedEntriesRemainVisibleAndFailTheCompletionGate() throws IOException {
        Path root = fixture();
        write(root, "migration/resolutions/001.json", batch("""
            {
              "sourceEntryKey": "materials/copper",
              "resolution": "PARTIALLY_MIGRATED",
              "target": "gt6modern:copper",
              "decision": "D012",
              "evidence": "Reviewed material definition",
              "testEvidence": ["CopperMaterialTest"]
            }
            """));

        var first = SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"));
        var second = SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"));
        assertEquals(first.files(), second.files());
        assertEquals(0, first.terminalCount());
        assertEquals(1, first.partialCount());
        assertEquals(2, first.unreviewedCount());
        assertThrows(IllegalStateException.class, first::requireComplete);

        var summary = JsonParser.parseString(
            first.files().get("migration/generated/semantic-coverage-summary.json")
        ).getAsJsonObject();
        assertFalse(summary.get("complete").getAsBoolean());
        assertEquals(0, summary.get("coverageBasisPoints").getAsInt());
        assertEquals(3333, summary.get("reviewedBasisPoints").getAsInt());
    }

    @Test
    void completeReviewedLedgerPassesAndRejectsTrackedDrift() throws IOException {
        Path root = fixture();
        write(root, "migration/resolutions/001.json", batch("""
            {
              "sourceEntryKey": "materials/copper",
              "resolution": "MIGRATED",
              "target": "gt6modern:copper",
              "decision": "D012",
              "evidence": "Reviewed material definition",
              "testEvidence": ["CopperMaterialTest"]
            },
            {
              "sourceEntryKey": "materials/cu-alias",
              "resolution": "CANONICAL_ALIAS",
              "target": "materials/copper",
              "decision": "D012",
              "evidence": "Legacy Cu aliases Copper",
              "testEvidence": []
            },
            {
              "sourceEntryKey": "assets/copper",
              "resolution": "MODERN_REPLACEMENT",
              "target": "assets/gt6modern/copper.png",
              "decision": "D058",
              "evidence": "Modern resource path",
              "testEvidence": ["MaterialAssetTest"]
            }
            """));
        var generated = SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"));
        generated.requireComplete();
        generated.writeTo(root);
        generated.verifyAgainst(root);
        assertEquals(3, generated.terminalCount());
        assertEquals(0, generated.partialCount());
        assertEquals(0, generated.unreviewedCount());

        write(root, "migration/generated/semantic-coverage-summary.json", "{}\n");
        assertThrows(IllegalStateException.class, () -> generated.verifyAgainst(root));
    }

    @Test
    void ledgerIsCompactLosslessJsonWithTrailingNewlineAndRetainedSchema() throws IOException {
        Path root = fixture();
        write(root, "migration/resolutions/001.json", batch("""
            {
              "sourceEntryKey": "materials/copper",
              "resolution": "MIGRATED",
              "target": "gt6modern:copper\\u2122 \\"quoted\\" \\u00e9",
              "decision": "D012",
              "evidence": "Reviewed\\nmultiline",
              "testEvidence": ["CopperMaterialTest", "CopperMaterial\\u2122Test"]
            }
            """));

        var first = SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"));
        var second = SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"));
        assertEquals(first.files(), second.files());

        String ledger = first.files().get("migration/generated/semantic-coverage-ledger.json");
        assertTrue(ledger.endsWith("\n"));
        assertFalse(ledger.substring(0, ledger.length() - 1).contains("\n"));

        var parsed = JsonParser.parseString(ledger).getAsJsonObject();
        assertEquals(1, parsed.get("schemaVersion").getAsInt());
        assertEquals(COMMIT, parsed.get("legacyCommit").getAsString());
        assertEquals(3, parsed.get("inventoryEntryCount").getAsInt());
        assertEquals(1, parsed.get("resolutionBatchCount").getAsInt());
        var entries = parsed.getAsJsonArray("entries");
        assertEquals(3, entries.size());
        var row = entries.get(0).getAsJsonObject();
        assertEquals("materials/copper", row.get("sourceEntryKey").getAsString());
        assertEquals("materials", row.get("category").getAsString());
        assertEquals("290", row.get("legacyId").getAsString());
        assertEquals("material-call", row.get("kind").getAsString());
        assertEquals("MT.java", row.get("sourcePath").getAsString());
        assertEquals(1, row.get("sourceLine").getAsInt());
        assertEquals("MIGRATED", row.get("resolution").getAsString());
        assertEquals("gt6modern:copper\u2122 \"quoted\" \u00e9", row.get("target").getAsString());
        assertEquals("D012", row.get("decision").getAsString());
        assertEquals("Reviewed\nmultiline", row.get("evidence").getAsString());
        assertEquals(2, row.getAsJsonArray("testEvidence").size());
        assertEquals("CopperMaterialTest", row.getAsJsonArray("testEvidence").get(0).getAsString());
        assertEquals("CopperMaterial\u2122Test", row.getAsJsonArray("testEvidence").get(1).getAsString());
        assertEquals("fixture", row.get("reviewSource").getAsString());

        String summary = first.files().get("migration/generated/semantic-coverage-summary.json");
        assertTrue(summary.contains("\n"));

        first.writeTo(root);
        first.verifyAgainst(root);
    }

    @Test
    void unknownSourceAndEvidenceFreeMigrationAreRejected() throws IOException {
        Path root = fixture();
        write(root, "migration/resolutions/001.json", batch("""
            {
              "sourceEntryKey": "materials/missing",
              "resolution": "MIGRATED",
              "target": "gt6modern:missing",
              "decision": "D000",
              "evidence": "Not present",
              "testEvidence": ["MissingTest"]
            }
            """));
        assertThrows(
            IllegalArgumentException.class,
            () -> SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"))
        );

        write(root, "migration/resolutions/001.json", batch("""
            {
              "sourceEntryKey": "materials/copper",
              "resolution": "MIGRATED",
              "target": "gt6modern:copper",
              "decision": "D012",
              "evidence": "Reviewed",
              "testEvidence": []
            }
            """));
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> SemanticCoverageGenerator.generate(root, root.resolve("migration/resolutions"))
        );
        assertTrue(failure.getMessage().contains("Missing test evidence"));
    }

    private Path fixture() throws IOException {
        Path root = temporaryDirectory.resolve("repo");
        Files.createDirectories(root.resolve("migration/resolutions"));
        write(root, "migration/generated/legacy-inventory.json", """
            {
              "schemaVersion": 2,
              "legacyCommit": "%s",
              "categories": {
                "materials": [
                  {
                    "entryKey": "materials/copper",
                    "category": "materials",
                    "legacyId": "290",
                    "kind": "material-call",
                    "source": {"path": "MT.java", "line": 1}
                  },
                  {
                    "entryKey": "materials/cu-alias",
                    "category": "materials",
                    "legacyId": "Cu",
                    "kind": "material-alias",
                    "source": {"path": "MT.java", "line": 2}
                  }
                ],
                "assets": [
                  {
                    "entryKey": "assets/copper",
                    "category": "assets",
                    "legacyId": "copper.png",
                    "kind": "asset-file",
                    "source": {"path": "copper.png", "line": 1}
                  }
                ]
              }
            }
            """.formatted(COMMIT));
        return root;
    }

    private static String batch(String entries) {
        return """
            {
              "schemaVersion": 1,
              "batchId": "fixture",
              "legacyCommit": "%s",
              "reviewStatus": "APPROVED_FOR_COVERAGE",
              "entries": [%s]
            }
            """.formatted(COMMIT, entries);
    }

    private static void write(Path root, String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
