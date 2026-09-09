// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
                boolean oreTag = entry.registration().variant().formId()
                    .equals(org.gt6modern.core.form.StarterMaterialForms.ORE.id());
                // T127G-W-I2 (D100): Nether bedrock-ore primaries carry a
                // third netherrack carrier in their ore tag.
                boolean netherrackCarrier = oreTag
                    && org.gt6modern.neoforge.registration.StarterOreBlockFamilies
                        .entries().stream().anyMatch(family -> family.hasNetherrackOre()
                            && family.material().id().equals(
                                entry.registration().variant().materialId()));
                List<String> layerCarriers = oreTag
                    ? org.gt6modern.core.worldgen.StoneLayerOreHosts.entries().stream()
                        .filter(carrier -> !carrier.small() && carrier.material().equals(
                            entry.registration().variant().materialId()))
                        .map(carrier -> carrier.id().toString()).toList()
                    : List.of();
                int ordinaryCount = (oreTag ? 2 : 1) + (netherrackCarrier ? 1 : 0);
                assertEquals(ordinaryCount + layerCarriers.size(), values.size(), resource);
                for (int index = 0; index < layerCarriers.size(); index++) {
                    assertEquals(layerCarriers.get(index), values.get(ordinaryCount + index).getAsString(), resource);
                }
                assertEquals(
                    entry.registration().itemId().toString(),
                    values.get(0).getAsString(),
                    resource
                );
                if (oreTag) {
                    String material = entry.registration().variant().materialId()
                        .value().path();
                    assertEquals(
                        "gt6modern:deepslate_" + material + "_ore",
                        values.get(1).getAsString(),
                        resource
                    );
                    if (netherrackCarrier) {
                        assertEquals(
                            "gt6modern:netherrack_" + material + "_ore",
                            values.get(2).getAsString(),
                            resource
                        );
                    }
                }
            }
        }
    }
}
