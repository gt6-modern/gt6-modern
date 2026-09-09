// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class StoneLayerOreSettingsTest {
    @Test
    void disablingDolomiteBoneActuallySuppressesTheOrePlacement() {
        var layer = OverworldStoneLayers.layers().stream()
            .filter(candidate -> candidate.layerId().equals("limestone_sedimentary_5"))
            .findFirst().orElseThrow();
        var settings = new StoneLayerOreSettings(true, Set.of("stonelayers.dolomite.bone"));
        var placed = new java.util.ArrayList<String>();
        StoneLayerOreSelector.select(false, layer.material(), layer.material(),
            layer.material(), layer.material(), settings.inlineSites(layer), -20,
            group -> true, new java.util.Random(0) {
                @Override public int nextInt(int bound) { return 0; }
            }, (material, small) -> { placed.add(material.toString()); return true; });
        assertEquals(List.of(), placed);
    }

    @Test
    void directedConfigurationDoesNotDisableTheReverseInterface() {
        var settings = new StoneLayerOreSettings(true,
            Set.of("doublelayers.chalk.quartzite.asbestos"));
        var chalk = MaterialId.gt6Modern("chalk");
        var quartzite = MaterialId.gt6Modern("quartzite");
        assertEquals(List.of("gt6modern:talc", "gt6modern:glauconite"),
            settings.interfaceSites(chalk, quartzite).stream()
                .map(site -> site.material().toString()).toList());
        assertEquals("gt6modern:asbestos",
            settings.interfaceSites(quartzite, chalk).getFirst().material().toString());
    }
}
