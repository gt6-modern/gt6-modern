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
    void vanillaIronIsAnExactMemberOfTheReviewedIronIngotTag() throws Exception {
        String resource = "data/c/tags/item/ingots/iron.json";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (input == null) throw new AssertionError("Missing generated Item tag: " + resource);
            JsonArray values = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject().getAsJsonArray("values");
            assertEquals(List.of("gt6modern:iron_ingot", "minecraft:iron_ingot"),
                values.asList().stream().map(value -> value.getAsString()).toList(), resource);
        }
    }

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
                var expected = new java.util.ArrayList<String>();
                expected.add(entry.registration().itemId().toString());

                boolean vanillaIronIngot = entry.registration().variant().materialId()
                    .equals(org.gt6modern.core.material.StarterMaterials.IRON_ID)
                    && entry.registration().variant().formId()
                        .equals(org.gt6modern.core.form.StarterMaterialForms.INGOT.id());
                if (vanillaIronIngot) expected.add("minecraft:iron_ingot");

                if (oreTag) {
                    var family = org.gt6modern.neoforge.registration.StarterOreBlockFamilies
                        .entries().stream().filter(candidate -> candidate.material().id()
                            .equals(entry.registration().variant().materialId())).findFirst().orElseThrow();
                    expected.add(family.deepslateId().toString());
                    family.sedimentOreIds().forEach(id -> expected.add(id.toString()));
                    if (family.hasNetherrackOre()) expected.add(family.netherrackOreId().toString());
                    org.gt6modern.core.worldgen.StoneLayerOreHosts.entries().stream()
                        .filter(carrier -> !carrier.small() && carrier.material().equals(
                            entry.registration().variant().materialId()))
                        .map(carrier -> carrier.id().toString()).forEach(expected::add);
                }
                assertEquals(expected, values.asList().stream().map(value -> value.getAsString()).toList(), resource);
            }
        }
    }
}
