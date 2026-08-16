// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class GeneratedItemTagsTest {
    @Test
    void everyCatalogEntryHasOneExactGeneratedTagValue() throws Exception {
        for (MaterialFormItemTag entry : StarterMaterialFormTags.entries()) {
            String tagPath = entry.tag().location().getPath();
            String resource = "data/c/tags/item/" + tagPath + ".json";
            try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
                if (input == null) {
                    throw new AssertionError("Missing generated Item tag: " + resource);
                }
                JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)
                ).getAsJsonObject();
                JsonArray values = root.getAsJsonArray("values");
                assertEquals(1, values.size(), resource);
                assertEquals(
                    entry.registration().itemId().toString(),
                    values.get(0).getAsString(),
                    resource
                );
            }
        }
    }
}
