// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.junit.jupiter.api.Test;

class MaterialFormVisualsTest {
    @Test
    void everyActiveFormAndTextureFamilyResolvesActualTextureResources() {
        for (var form : CompleteContentCatalog.loadDefault().activeForms()) {
            for (var family : StaticMaterialTextureSet.values()) {
                var textures = MaterialFormVisuals.textures(form, family.name(), form.kind() == ContentKind.BLOCK);
                assertFalse(textures.isEmpty(), form.path());
                for (var texture : textures.values()) {
                    if (texture.getNamespace().equals("minecraft")) continue;
                    assertNotNull(getClass().getResource("/assets/gt6modern/textures/" + texture.getPath() + ".png"),
                        form.path() + " -> " + texture);
                }
            }
        }
    }

    @Test
    void hostAndCrateAliasesPreserveTheirExactSourceShapes() {
        var catalog = CompleteContentCatalog.loadDefault();
        assertEquals("oreDust", MaterialFormVisuals.shape(catalog.form("ore_gravel").orElseThrow()));
        assertEquals("crateGtIngot", MaterialFormVisuals.shape(catalog.form("crate_gt64_ingot").orElseThrow()));
        assertEquals("minecraft:item/iron_helmet", MaterialFormVisuals.shape(catalog.form("armor_helmet").orElseThrow()));
    }

    @Test
    void rawOreKeepsItsOwnIconDespiteTheStandardOreProcessingTag() {
        var raw = CompleteContentCatalog.loadDefault().form("ore_raw").orElseThrow();
        assertEquals("oreRaw", MaterialFormVisuals.shape(raw));
        assertEquals("gt6modern:item/material_family/metallic/oreraw",
            MaterialFormVisuals.textures(raw, "METALLIC", false).get("layer0").toString());
    }
}
