// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class UniversalReviewedResourceProjectionTest {

    private static JsonObject baseRow() {
        return JsonParser.parseString("""
            {"sourceEntryKey":"fixture","modernId":"gt6modern:distillery/fixture","legacyProvenance":{},
             "recipeMap":"gt6modern:distillery",
             "itemInputs":[{"selector":{"kind":"item","id":"minecraft:nether_wart","components":{}},"count":1}],
             "outputs":[{"item":"minecraft:apple","count":1}],
             "fluidInputs":[],"fluidOutputs":[],
             "durationTicks":48,"energyType":"gt6modern:heat","energyUnitsPerTick":16}
            """).getAsJsonObject();
    }

    private static JsonObject generatedJson(JsonObject row) {
        var files = UniversalReviewedRecipes.generate(List.of(row));
        String path = "neoforge/src/generated/resources/data/"
            + row.get("modernId").getAsString().replace(":", "/gt6modern/universal_recipes/") + ".json";
        return JsonParser.parseString(files.get(path)).getAsJsonObject();
    }

    private static String generatedText(JsonObject row) {
        var files = UniversalReviewedRecipes.generate(List.of(row));
        String path = "neoforge/src/generated/resources/data/"
            + row.get("modernId").getAsString().replace(":", "/gt6modern/universal_recipes/") + ".json";
        return files.get(path);
    }

    @Test
    void omittedChancesSerializeAsFullDefault() {
        var row = baseRow();
        var json = generatedJson(row);
        assertEquals(10000, json.getAsJsonArray("output_chances").get(0).getAsInt());
    }

    @Test
    void explicitNativeChanceZeroIsPreserved() {
        var row = baseRow();
        row.add("outputChances", JsonParser.parseString("[0]"));
        var json = generatedJson(row);
        assertEquals(0, json.getAsJsonArray("output_chances").get(0).getAsInt());
    }

    @Test
    void explicitNonDefaultChanceIsPreserved() {
        var row = baseRow();
        row.add("outputChances", JsonParser.parseString("[5000]"));
        var json = generatedJson(row);
        assertEquals(5000, json.getAsJsonArray("output_chances").get(0).getAsInt());
    }

    @Test
    void omittedFlagsSerializeAsDomainDefaults() {
        var json = generatedJson(baseRow());
        var flags = json.getAsJsonObject("flags");
        assertEquals(false, flags.get("needs_empty_output").getAsBoolean());
        assertEquals(false, flags.get("no_nbt_checks").getAsBoolean());
        assertEquals(true, flags.get("can_be_buffered").getAsBoolean());
    }

    @Test
    void explicitFlagOverridesSerialize() {
        var row = baseRow();
        var flags = new JsonObject();
        flags.addProperty("needsEmptyOutput", true);
        flags.addProperty("noNBTChecks", true);
        flags.addProperty("canBeBuffered", false);
        row.add("flags", flags);
        var json = generatedJson(row).getAsJsonObject("flags");
        assertEquals(true, json.get("needs_empty_output").getAsBoolean());
        assertEquals(true, json.get("no_nbt_checks").getAsBoolean());
        assertEquals(false, json.get("can_be_buffered").getAsBoolean());
    }

    @Test
    void removedComponentsSerializeSortedAsArrayFromSet() {
        var row = baseRow();
        var output = row.getAsJsonArray("outputs").get(0).getAsJsonObject();
        output.add("removedComponents", JsonParser.parseString("[\"minecraft:food\",\"minecraft:damage\"]"));
        var json = generatedJson(row);
        var removed = json.getAsJsonArray("outputs").get(0).getAsJsonObject()
            .getAsJsonArray("removed_components");
        assertEquals(2, removed.size());
        assertEquals("minecraft:damage", removed.get(0).getAsString());
        assertEquals("minecraft:food", removed.get(1).getAsString());
    }

    @Test
    void catalogMaterialSelectorAliasesAreNormalizedToCanonicalCatalogIds() {
        var row = baseRow();
        var selector = new JsonObject();
        selector.addProperty("kind", "catalog_material");
        selector.addProperty("material", "gt6modern:copper");
        selector.addProperty("formPath", "tiny_dust");
        row.getAsJsonArray("itemInputs").get(0).getAsJsonObject().add("selector", selector);
        var json = generatedJson(row);
        var emitted = json.getAsJsonArray("item_inputs").get(0).getAsJsonObject().getAsJsonObject("selector");
        assertEquals("catalog_material", emitted.get("kind").getAsString());
        assertEquals("gt6modern:copper", emitted.get("material").getAsString());
        assertEquals("dust_tiny", emitted.get("form").getAsString());
        assertTrue(!emitted.has("formPath"), emitted.toString());
    }

    @Test
    void catalogMaterialSelectorChemicalAliasMapsToPyrolusite() {
        var row = baseRow();
        var selector = new JsonObject();
        selector.addProperty("kind", "catalog_material");
        selector.addProperty("material", "gt6modern:manganese_dioxide");
        selector.addProperty("formPath", "dust");
        row.getAsJsonArray("itemInputs").get(0).getAsJsonObject().add("selector", selector);
        var json = generatedJson(row);
        var emitted = json.getAsJsonArray("item_inputs").get(0).getAsJsonObject().getAsJsonObject("selector");
        assertEquals("catalog_material", emitted.get("kind").getAsString());
        assertEquals("gt6modern:pyrolusite", emitted.get("material").getAsString());
        assertEquals("dust", emitted.get("form").getAsString());
        assertTrue(!emitted.has("formPath"), emitted.toString());
    }

    @Test
    void materialSelectorRuntimeIdsRemainUnchanged() {
        var row = baseRow();
        var selector = new JsonObject();
        selector.addProperty("kind", "material");
        selector.addProperty("material", "gt6modern:copper");
        selector.addProperty("form", "gt6modern:tiny_dust");
        row.getAsJsonArray("itemInputs").get(0).getAsJsonObject().add("selector", selector);
        var json = generatedJson(row);
        var emitted = json.getAsJsonArray("item_inputs").get(0).getAsJsonObject().getAsJsonObject("selector");
        assertEquals("gt6modern:copper", emitted.get("material").getAsString());
        assertEquals("gt6modern:tiny_dust", emitted.get("form").getAsString());
    }

    @Test
    void generateDoesNotMutateSourceRow() {
        var row = baseRow();
        var expected = row.toString();
        UniversalReviewedRecipes.generate(List.of(row));
        assertEquals(expected, row.toString());
    }

    @Test
    void repeatedGenerationIsByteStable() {
        var row = baseRow();
        assertEquals(generatedText(row), generatedText(row));
    }

    @Test
    void renderedResourceHasNoTrailingNewlineAndSpecialKeyOrderingApplied() {
        var resource = new JsonObject();
        resource.addProperty("z_first", 1);
        resource.addProperty("type", "fixture");
        resource.addProperty("parent", "fixture_parent");
        resource.addProperty("neoforge:conditions", 1);
        resource.addProperty("aaa_last", 2);
        String rendered = UniversalReviewedRecipes.renderResource(resource);
        assertTrue(!rendered.endsWith("\n"), "no trailing newline");
        assertTrue(rendered.indexOf("\"neoforge:conditions\"") < rendered.indexOf("\"type\""), rendered);
        assertTrue(rendered.indexOf("\"type\"") < rendered.indexOf("\"parent\""), rendered);
        assertTrue(rendered.indexOf("\"parent\"") < rendered.indexOf("\"aaa_last\""), rendered);
        assertTrue(rendered.indexOf("\"aaa_last\"") < rendered.indexOf("\"z_first\""), rendered);
    }
}
