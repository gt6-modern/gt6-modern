// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Independent generator tests for the weight field added alongside the legacy
 * {@code setMaterialStats(amount, weight)} amount expression.
 */
class B04FormWeightGeneratorTest {

    private static final long U = 648_648_000L;

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    private static JsonObject form(JsonArray entries, String legacyId) {
        for (JsonElement element : entries) {
            JsonObject object = element.getAsJsonObject();
            if (legacyId.equals(object.get("legacyId").getAsString())) {
                return object;
            }
        }
        throw new AssertionError("Missing generated form with legacyId " + legacyId);
    }

    @Test
    void generatedFormsPreserveLegacyAmountAndExposeWeight() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var result = LegacyFormContentCatalogGenerator.generate(root);

        JsonArray entries = JsonParser.parseString(
            result.files().get("migration/generated/form-item-block-catalog.json")
        ).getAsJsonObject().getAsJsonArray("forms");

        JsonObject oreRaw = form(entries, "oreRaw");
        assertEquals("-1", oreRaw.get("amountExpression").getAsString());
        assertEquals("2*U", oreRaw.get("weightExpression").getAsString());

        JsonObject crateGtRaw = form(entries, "crateGtRaw");
        assertEquals("-1, U * 32", crateGtRaw.get("amountExpression").getAsString());
        assertEquals("U * 32", crateGtRaw.get("weightExpression").getAsString());

        JsonObject crateGt64Raw = form(entries, "crateGt64Raw");
        assertEquals("-1, U *128", crateGt64Raw.get("amountExpression").getAsString());
        assertEquals("U *128", crateGt64Raw.get("weightExpression").getAsString());

        JsonObject blockRaw = form(entries, "blockRaw");
        assertEquals("-1, U * 18", blockRaw.get("amountExpression").getAsString());
        assertEquals("U * 18", blockRaw.get("weightExpression").getAsString());

        JsonObject ingot = form(entries, "ingot");
        assertEquals("U", ingot.get("amountExpression").getAsString());
        assertEquals("U", ingot.get("weightExpression").getAsString());

        JsonObject alloy = form(entries, "alloy");
        assertEquals("", alloy.get("amountExpression").getAsString());
        assertEquals("U", alloy.get("weightExpression").getAsString());

        JsonObject armor = form(entries, "armor");
        assertEquals("", armor.get("amountExpression").getAsString());
        assertEquals("U", armor.get("weightExpression").getAsString());
    }

    @Test
    void defaultWeightIsSingleUnitForFormsWithoutExplicitWeight() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var result = LegacyFormContentCatalogGenerator.generate(root);

        JsonArray entries = JsonParser.parseString(
            result.files().get("migration/generated/form-item-block-catalog.json")
        ).getAsJsonObject().getAsJsonArray("forms");

        // The verified default mWeight=U applies when no explicit weight was declared.
        JsonObject ingot = form(entries, "ingot");
        assertEquals(Long.toString(U), Long.toString(parseWeightDefault(ingot)));
    }

    private static long parseWeightDefault(JsonObject object) {
        String weight = object.get("weightExpression").getAsString();
        if (weight.equals("U")) {
            return U;
        }
        throw new AssertionError("Expected default weight U but was " + weight);
    }

    @Test
    void tsvSchemaVersionTwoAndFormRowHeightStayStable() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var result = LegacyFormContentCatalogGenerator.generate(root);

        String resource = result.files().get(
            "core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv"
        );
        assertTrue(resource.startsWith("schemaVersion\t2\n"),
            "Generator TSV schema version must be 2 after adding weight");

        List<String> formRows = new ArrayList<>();
        for (String line : resource.split("\n", -1)) {
            if (line.startsWith("FORM\t")) {
                formRows.add(line);
            }
        }

        assertTrue(formRows.stream().anyMatch(line -> line.split("\t", -1).length == 14),
            "FORM rows must carry 14 columns including weight");
        for (String row : formRows) {
            assertEquals(14, row.split("\t", -1).length,
                "Every FORM row must have 14 columns: " + row);
        }
    }
}
