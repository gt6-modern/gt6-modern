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
    void generatedStoneTagsContainTheExactSourceOrderedPhysicalHosts()
            throws IOException {
        // First physical-host occurrence in the complete source list, not the
        // old partial catalog's appended Granite/Diorite placeholders.
        List<String> hosts = List.of(
            "komatiite", "kimberlite", "basalt", "andesite", "marble", "limestone",
            "granite_black", "granite_red", "granite", "diorite", "greenschist",
            "blueschist", "shale", "slate", "quartzite"
        );
        assertEquals(hosts.stream().map(host -> "gt6modern:" + host).toList(),
            values("/data/minecraft/tags/block/stone_ore_replaceables.json"));
        assertEquals(hosts.stream().map(host -> "gt6modern:deepslate_" + host).toList(),
            values("/data/minecraft/tags/block/deepslate_ore_replaceables.json"));
        List<String> expectedToolTagSlice = hosts.stream().flatMap(host ->
            java.util.stream.Stream.of("gt6modern:" + host, "gt6modern:deepslate_" + host,
                "gt6modern:cobble_" + host, "gt6modern:mossy_" + host)).toList();
        assertExactSlice(
            "/data/minecraft/tags/block/mineable/pickaxe.json",
            expectedToolTagSlice
        );
        assertEquals(expectedToolTagSlice,
            values("/data/minecraft/tags/block/needs_stone_tool.json"));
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
