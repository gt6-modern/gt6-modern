// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DynamicRecipeExtractionTest {
    @Test
    void realAddRecipeXListenerCallIsExtractedWithItsArguments() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var generated = LegacyRecipeCatalogGenerator.generate(
            Path.of(System.getProperty("gt6modern.repoRoot")));
        var calls = JsonParser.parseString(generated.files().get(
            "migration/generated/recipe-catalog.json")).getAsJsonObject()
            .getAsJsonArray("recipeCalls");
        JsonObject found = null;
        for (var element : calls) {
            var row = element.getAsJsonObject();
            var source = row.getAsJsonObject("source");
            if (source.get("path").getAsString().endsWith("Loader_Recipes_Other.java")
                    && source.get("line").getAsInt() == 193) {
                found = row;
                break;
            }
        }
        assertTrue(found != null, "Pinned Other L193 addRecipeX must not disappear from the rule source set");
        assertEquals("addRecipeX", found.get("method").getAsString());
        assertEquals("RM.Mixer", found.get("receiver").getAsString());
        assertEquals("unresolved", found.get("status").getAsString());
        assertTrue(found.getAsJsonArray("args").get(3).getAsJsonObject()
            .get("text").getAsString().contains("aEvent.mStack"));
    }
}
