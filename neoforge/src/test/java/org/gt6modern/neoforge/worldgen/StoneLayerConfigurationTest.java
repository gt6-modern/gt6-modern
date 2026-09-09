// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.Random;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerOreSelector;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.junit.jupiter.api.Test;

class StoneLayerConfigurationTest {
    @Test
    void configuredFeatureSiteSwitchActuallySuppressesDolomiteBoneSelection() {
        var configuration = StoneLayerConfiguration.CODEC.parse(JsonOps.INSTANCE,
            JsonParser.parseString("{\"disabled_sites\":[\"stonelayers.dolomite.bone\"]}"))
            .getOrThrow();
        var layer = OverworldStoneLayers.layers().stream()
            .filter(value -> value.layerId().equals("limestone_sedimentary_5")).findFirst().orElseThrow();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        var defaultChoice = StoneLayerOreSelector.selectWindow(false, window,
            StoneLayerConfiguration.DEFAULT.settings().inlineSites(layer), -20, group -> true,
            new Random(0) { @Override public int nextInt(int bound) { return 0; } },
            (material, small) -> material.toString().equals("gt6modern:bone"));
        assertTrue(defaultChoice.isPresent(), "The same source site must place Bone with default settings");
        var selected = StoneLayerOreSelector.selectWindow(false, window,
            configuration.settings().inlineSites(layer), -20, group -> true,
            new Random(0) { @Override public int nextInt(int bound) { return 0; } },
            (material, small) -> material.toString().equals("gt6modern:bone"),
            configuration.settings());
        assertTrue(selected.isEmpty());
    }

    @Test
    void oldEmptyConfiguredFeatureRetainsAllDefaultSites() {
        var configuration = StoneLayerConfiguration.CODEC.parse(JsonOps.INSTANCE,
            JsonParser.parseString("{}")).getOrThrow();
        assertTrue(configuration.settings().enabled());
        assertTrue(configuration.settings().disabledSites().isEmpty());
    }
}
