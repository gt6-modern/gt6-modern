// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LegacyFormContentCatalogGeneratorTest {
    @Test
    void completeCatalogIsDeterministicAndCapabilityDerived() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path legacyRoot = Path.of(System.getProperty("gt6modern.legacyRoot"));
        var first = LegacyFormContentCatalogGenerator.generate(root, legacyRoot);
        var second = LegacyFormContentCatalogGenerator.generate(root, legacyRoot);

        assertEquals(first.files(), second.files());
        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/form-item-block-summary.json"
        )).getAsJsonObject();
        assertEquals(452, summary.get("formDefinitionCount").getAsInt());
        assertEquals(326, summary.get("activeFormCount").getAsInt());
        assertEquals(78_655, summary.get("materialFormVariantCount").getAsInt());
        assertEquals(1_397, summary.get("standaloneItemCount").getAsInt());
        assertEquals(101, summary.get("standaloneBlockCount").getAsInt());
        String resource = first.files().get(
            "core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv"
        );
        assertTrue(resource.startsWith("schemaVersion\t1\n"));
        assertTrue(resource.contains("\nVARIANTS\t"));
        assertFalse(resource.lines().anyMatch(line -> line.endsWith("\t")));
        assertTrue(first.files().get("migration/generated/form-item-block-catalog.json")
            .contains("no registry Cartesian product"));
    }
}
