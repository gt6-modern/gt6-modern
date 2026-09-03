// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LegacyFluidCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void completeCatalogExpandsOwnedCreationAndResolvesEveryAlias() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyFluidCatalogGenerator.generate(root);
        var second = LegacyFluidCatalogGenerator.generate(root);

        assertEquals(first.files(), second.files());
        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/fluid-catalog-summary.json"
        )).getAsJsonObject();
        assertEquals(681, summary.get("ownedFluidCount").getAsInt());
        assertEquals(152, summary.get("fixedContainerCount").getAsInt());
        assertEquals(453, summary.get("aliasCandidateCount").getAsInt());
        assertEquals(335, summary.getAsJsonObject("aliasResolutionCounts")
            .get("MIGRATED").getAsInt());
        assertEquals(116, summary.getAsJsonObject("aliasResolutionCounts")
            .get("PHASE_13_COMPAT").getAsInt());
        String catalog = first.files().get("migration/generated/fluid-catalog.json");
        JsonObject catalogJson = JsonParser.parseString(catalog).getAsJsonObject();
        assertTrue(catalog.contains("\"id\": \"gt6modern:heliumplasma\""));
        assertTrue(catalog.contains("\"id\": \"gt6modern:molten_copper\""));
        assertTrue(catalog.contains("\"id\": \"gt6modern:molten_bronze\""));
        assertTrue(catalog.contains("\"id\": \"gt6modern:dye_watermixed_lightblue\""));
        JsonObject bronze = catalogJson.getAsJsonArray("fluids").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(fluid -> fluid.get("id").getAsString().equals("gt6modern:molten_bronze"))
            .findFirst().orElseThrow();
        assertEquals(1_357, bronze.get("temperatureKelvin").getAsInt());
        assertTrue(first.files().get(
            "core/src/main/resources/org/gt6modern/core/fluid/generated/fluid-catalog.tsv"
        ).startsWith("schemaVersion\t1\n"));
    }
}
