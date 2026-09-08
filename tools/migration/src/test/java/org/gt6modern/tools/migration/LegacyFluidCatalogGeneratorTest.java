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

    @Test void pinnedMaterialVolumesKeepL144AndExplicitExceptionsWithoutRescalingBottles() throws IOException {
        var generated = LegacyFluidCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var catalog = JsonParser.parseString(generated.files().get("migration/generated/fluid-catalog.json")).getAsJsonObject();
        // CS129 L=144; FL1074 molten default L; Loader214 explicit Alumina504,
        // Loader195 Blaze9L; Loader121-125 dyeL/cfoam100; FL1087 generic create1000.
        String[] ids = {"molten_aluminium_fluoride", "molten_copper", "molten_alumina", "blaze",
            "dye_watermixed_black", "dye_flower_blue", "dye_chemical_red", "cfoam_black", "distilled_water"};
        long[] expected = {144,144,504,1296,144,144,144,100,1000};
        var checks = new java.util.ArrayList<org.junit.jupiter.api.function.Executable>();
        for (int index = 0; index < ids.length; index++) {
            String id = "gt6modern:" + ids[index];
            long amount = expected[index];
            checks.add(() -> {
                var fluid = catalog.getAsJsonArray("fluids").asList().stream().map(JsonElement::getAsJsonObject)
                    .filter(row -> row.get("id").getAsString().equals(id)).findFirst().orElseThrow();
                assertEquals(amount, fluid.get("amountPerMaterialUnitMb").getAsLong(), id);
            });
        }
        checks.add(() -> {
            assertEquals(152, catalog.getAsJsonArray("fixedContainers").size());
            for (var item : catalog.getAsJsonArray("fixedContainers")) assertEquals(250, item.getAsJsonObject().get("amountMb").getAsInt());
        });
        org.junit.jupiter.api.Assertions.assertAll(checks);
    }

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
