// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LegacyMaterialCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void completeCatalogIsDeterministicAndCoversEveryMaterialCandidate() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyMaterialCatalogGenerator.generate(root);
        var second = LegacyMaterialCatalogGenerator.generate(root);

        assertEquals(first.files(), second.files());
        JsonObject inventory = JsonParser.parseString(first.files().get(
            "migration/generated/material-catalog-summary.json"
        )).getAsJsonObject();
        assertEquals(1497, inventory.get("identityCount").getAsInt());
        assertEquals(0, inventory.get("unmappedInventoryCount").getAsInt());
        assertEquals(0, inventory.get("unresolvedInternalAliasCount").getAsInt());
        assertFalse(first.files().get("migration/generated/material-catalog.json")
            .contains("Fake\""));
        assertTrue(first.files().get("migration/generated/material-catalog.json")
            .contains("MT.Copper"));
        assertTrue(first.files().get(
            "core/src/main/resources/org/gt6modern/core/material/generated/material-catalog.tsv"
        ).startsWith("schemaVersion\t1\n"));
    }
}
