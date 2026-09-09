// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.gt6modern.core.content.CompleteContentCatalog;
import org.junit.jupiter.api.Test;

class StandaloneToolVisualsTest {
    @Test
    void everyRegisteredToolHasExactLayerResourcesAndSourceDefaults() {
        int count = 0;
        for (var entry : CompleteContentCatalog.loadDefault().standaloneItems()) {
            if (!entry.legacyIdentity().startsWith("ToolsGT.")) continue;
            count++;
            var definition = StandaloneToolVisuals.require(entry.registryPath().substring("standalone_tool_".length()));
            assertEquals(2, definition.layers().size());
            for (var channel : new StandaloneToolVisuals.Channel[] {
                    StandaloneToolVisuals.Channel.PRIMARY, StandaloneToolVisuals.Channel.SECONDARY}) {
                assertNotNull(CompleteMaterialAppearance.require(definition.defaultMaterial(channel)));
            }
            for (var layer : definition.layers()) {
                for (var family : StaticMaterialTextureSet.values()) {
                    for (boolean overlay : new boolean[] {false, true}) {
                        String path = "/assets/gt6modern/textures/" + layer.texture(family.name(), overlay).getPath() + ".png";
                        assertNotNull(getClass().getResource(path), entry.legacyIdentity() + " -> " + path);
                    }
                }
            }
        }
        assertEquals(67, count);
    }

    @Test
    void sourceLayerOrderAndEmptyElectricHeadRuleStayDistinct() {
        var pickaxe = StandaloneToolVisuals.require("pickaxe");
        assertEquals("stick", pickaxe.layers().get(0).shape());
        assertEquals("toolHeadPickaxe", pickaxe.layers().get(1).shape());
        assertEquals(StandaloneToolVisuals.Channel.SECONDARY, pickaxe.layers().get(0).channel());
        var chainsaw = StandaloneToolVisuals.require("chainsaw_lv");
        assertEquals(true, chainsaw.layers().get(0).hideWhenEmpty());
        assertEquals("icon:POWER_UNIT_LV", chainsaw.layers().get(1).shape());
        assertEquals(false, chainsaw.layers().get(1).hideWhenEmpty());
    }
}
