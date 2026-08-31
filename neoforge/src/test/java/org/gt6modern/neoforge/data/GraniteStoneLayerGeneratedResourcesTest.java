// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Generated-resource lock for the corrected D093 Granite stone-layer order. */
class GraniteStoneLayerGeneratedResourcesTest {
    @Test
    void generatedStoneTagsKeepDioriteBeforeThePhysicalGraniteBlocks()
            throws IOException {
        assertExactTail(
            "/data/minecraft/tags/block/stone_ore_replaceables.json",
            List.of("gt6modern:diorite", "gt6modern:granite")
        );
        assertExactTail(
            "/data/minecraft/tags/block/deepslate_ore_replaceables.json",
            List.of("gt6modern:deepslate_diorite", "gt6modern:deepslate_granite")
        );

        List<String> expectedToolTagSlice = List.of(
            "gt6modern:granite_red",
            "gt6modern:deepslate_granite_red",
            "gt6modern:diorite",
            "gt6modern:deepslate_diorite",
            "gt6modern:granite",
            "gt6modern:deepslate_granite"
        );
        assertExactSlice(
            "/data/minecraft/tags/block/mineable/pickaxe.json",
            expectedToolTagSlice
        );
        assertExactSlice(
            "/data/minecraft/tags/block/needs_stone_tool.json",
            expectedToolTagSlice
        );
    }

    private static void assertExactTail(String path, List<String> expected)
            throws IOException {
        List<String> actual = values(path);
        assertEquals(expected, actual.subList(actual.size() - expected.size(), actual.size()));
    }

    private static void assertExactSlice(String path, List<String> expected)
            throws IOException {
        List<String> actual = values(path);
        int start = actual.indexOf(expected.getFirst());
        assertTrue(start >= 0, () -> "Missing generated tag anchor: " + expected.getFirst());
        assertEquals(expected, actual.subList(start, start + expected.size()));
    }

    private static List<String> values(String path) throws IOException {
        try (InputStream input = GraniteStoneLayerGeneratedResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing generated resource: " + path);
            JsonObject object = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
            return object.getAsJsonArray("values").asList().stream()
                .map(element -> element.getAsString())
                .toList();
        }
    }
}
