// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Mutation-sensitive resource oracle for the isolated Aventurine-B batch. */
class AventurineBGeneratedResourcesTest {
    private static List<String> withLayerHosts(String material, List<String> ordinary) {
        // Each of these source random gems is eligible on all sixteen physical
        // normal/deep hosts; keep this independent of the production ID builder.
        var expected = new java.util.ArrayList<>(ordinary);
        for (String host : List.of("stone", "komatiite", "kimberlite", "basalt", "andesite",
                "marble", "limestone", "granite_black", "granite_red", "granite", "diorite",
                "greenschist", "blueschist", "shale", "slate", "quartzite")) {
            expected.add("gt6modern:stone_layer_" + host + "__" + material + "_small_ore");
            expected.add("gt6modern:stone_layer_deepslate_" + host + "__" + material + "_small_ore");
        }
        return expected;
    }

    private static final Map<String, String> CHINESE = Map.of(
        "black_aventurine", "黑砂金石",
        "blue_aventurine", "蓝砂金石",
        "red_aventurine", "红砂金石"
    );
    // D213: the legacy RGBA keeps its C8 data alpha in StarterMaterialTextureCatalogTest;
    // the rendered model tint is the opaque RGB the legacy renderer used.
    private static final Map<String, String> RENDER_COLORS = Map.of(
        "black_aventurine", "FF323232",
        "blue_aventurine", "FF43678A",
        "red_aventurine", "FF742E21"
    );

    @Test
    void exactFourHostTagsModelsLootAndBilingualNamesExist() throws IOException {
        JsonObject english = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject chinese = loadJson("/assets/gt6modern/lang/zh_cn.json");
        for (String path : List.of(
            "black_aventurine", "blue_aventurine", "red_aventurine"
        )) {
            String englishName = switch (path) {
                case "black_aventurine" -> "Black Aventurine";
                case "blue_aventurine" -> "Blue Aventurine";
                case "red_aventurine" -> "Red Aventurine";
                default -> throw new AssertionError(path);
            };
            assertEquals(englishName, english.get("material.gt6modern." + path).getAsString());
            assertEquals(CHINESE.get(path), chinese.get("material.gt6modern." + path).getAsString());
            assertEquals(
                "Gravel Small " + englishName + " Ore",
                english.get("block.gt6modern.gravel_small_" + path + "_ore").getAsString()
            );
            assertEquals(
                "砂砾小" + CHINESE.get(path) + "矿石",
                chinese.get("block.gt6modern.gravel_small_" + path + "_ore").getAsString()
            );

            JsonObject tag = loadJson("/data/c/tags/item/small_ores/" + path + ".json");
            assertEquals(
                withLayerHosts(path, List.of(
                    "gt6modern:small_" + path + "_ore",
                    "gt6modern:deepslate_small_" + path + "_ore",
                    "gt6modern:gravel_small_" + path + "_ore",
                    "gt6modern:sand_small_" + path + "_ore"
                )),
                tag.getAsJsonArray("values").asList().stream()
                    .map(element -> element.getAsString()).toList(),
                path
            );

            JsonObject gravelModel = loadJson(
                "/assets/gt6modern/models/block/gravel_small_" + path + "_ore.json"
            );
            assertEquals(
                "minecraft:block/gravel",
                gravelModel.getAsJsonObject("textures").get("host").getAsString()
            );
            assertEquals(
                RENDER_COLORS.get(path),
                gravelModel.getAsJsonArray("elements").get(1).getAsJsonObject()
                    .getAsJsonObject("faces").getAsJsonObject("north")
                    .getAsJsonObject("neoforge_data").get("color").getAsString()
            );

            for (String block : List.of(
                path + "_ore",
                "deepslate_" + path + "_ore",
                "small_" + path + "_ore",
                "deepslate_small_" + path + "_ore",
                "gravel_small_" + path + "_ore",
                "sand_small_" + path + "_ore"
            )) {
                assertTrue(loadJson("/assets/gt6modern/blockstates/" + block + ".json").has("variants"));
                JsonObject loot = loadJson("/data/gt6modern/loot_table/blocks/" + block + ".json");
                assertEquals(
                    "minecraft:survives_explosion",
                    loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                        .getAsJsonArray("conditions").get(0).getAsJsonObject()
                        .get("condition").getAsString(),
                    block
                );
            }
        }
    }

    private static JsonObject loadJson(String path) throws IOException {
        try (InputStream stream = AventurineBGeneratedResourcesTest.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing generated resource: " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
    }
}
