// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompleteStoneLayerSiteParityTest {
    @Test
    void everyDirectedInterfaceSourceSiteCanPlaceAndGenerateItsIndicator() throws Exception {
        var rows = read("complete-interface-sites.tsv");
        for (var row : rows) {
            var top = new org.gt6modern.core.material.MaterialId(
                org.gt6modern.core.registry.NamespacedId.parse(row[0]));
            var bottom = new org.gt6modern.core.material.MaterialId(
                org.gt6modern.core.registry.NamespacedId.parse(row[1]));
            var expectedMaterial = row[3];
            int y = Math.max(-60, Integer.parseInt(row[5]) - 64);
            var placed = new java.util.ArrayList<String>();
            var choice = StoneLayerOreSelector.select(false, bottom, bottom, top, top,
                List.of(), y, group -> true, new java.util.Random(0) {
                    @Override public int nextInt(int bound) { return 0; }
                }, (material, small) -> {
                    if (!material.toString().equals(expectedMaterial)) return false;
                    placed.add(material.toString());
                    return true;
                });
            assertEquals(List.of(expectedMaterial), placed, "interface source L" + row[2]);
            assertEquals(true, choice.orElseThrow().generateIndicators(),
                "interface source L" + row[2]);
        }
    }

    @Test
    void eachLiveInlineSourceSiteRetainsItsSelectionParameters() throws Exception {
        var layers = OverworldStoneLayers.layers();
        var sourceLayers = read("complete-stone-layers.tsv");
        var sites = read("complete-inline-sites.tsv");
        for (int index = 0; index < sourceLayers.size(); index++) {
            String sourceLine = sourceLayers.get(index)[1];
            var expectedSites = sites.stream().filter(row -> row[1].equals(sourceLine)).toList();
            // Every occurrence is kept, including repeated material/band sites.
            var actualSites = layers.get(index).inlineSites();
            assertEquals(expectedSites.size(), actualSites.size(), "layer source L" + sourceLine);
            for (int siteIndex = 0; siteIndex < expectedSites.size(); siteIndex++) {
                var expected = expectedSites.get(siteIndex);
                var actual = actualSites.get(siteIndex);
                String context = "inline source L" + expected[0];
                assertEquals(expected[2], actual.material().toString(), context);
                assertEquals(Integer.parseInt(expected[3]), actual.chanceDivisor(), context);
                assertEquals(Math.max(-60, Integer.parseInt(expected[4]) - 64),
                    actual.minimumYInclusive(), context);
                assertEquals(Integer.parseInt(expected[5]) - 64, actual.maximumYInclusive(), context);
                assertEquals(Boolean.parseBoolean(expected[6]), actual.generateIndicators(), context);
                assertEquals(Arrays.stream(expected[7].split(",")).filter(s -> !s.isEmpty()).sorted().toList(),
                    actual.biomes().stream().map(Enum::name).sorted().toList(), context);
            }
        }
    }

    private List<String[]> read(String resource) throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
            getClass().getResourceAsStream(resource), StandardCharsets.UTF_8))) {
            return reader.lines().filter(line -> !line.startsWith("#") && !line.isBlank())
                .map(line -> line.split("\t", -1)).toList();
        }
    }
}
