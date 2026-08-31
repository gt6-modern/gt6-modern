// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Independent legacy-source locks for T127G-MAT-RANDOM-GEM-ONYX-JADE. */
class OnyxJadeMaterialsTest {
    @Test
    void valuesKeepGlobalLegacyNumericIdOrder() {
        assertEquals(
            List.of("jade", "onyx_red", "onyx_black"),
            OnyxJadeMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
    }

    @Test
    void jadeIsTheSimpleMortarGemWithoutInventedDecomposition() {
        Material jade = OnyxJadeMaterials.JADE;
        assertEquals(MaterialId.gt6Modern("jade"), jade.id());
        assertEquals(MaterialKind.SIMPLE, jade.kind());
        assertEquals(new ThermalProperties(1000, 3000), jade.thermalProperties());
        assertEquals(new RgbaColor(100, 255, 125, 255), jade.solidColor());
        assertEquals(List.of(), jade.components());
        assertCommonForms(jade);
        assertTrue(jade.hasTag(MaterialTags.MORTAR_GRINDABLE));
        assertFalse(jade.hasTag(MaterialTags.DECOMPOSABLE));
    }

    @Test
    void onyxPairKeepsCanonicalIdsColorsAndOnePartSilica() {
        assertOnyx(OnyxJadeMaterials.ONYX_RED, "onyx_red", new RgbaColor(255, 88, 77, 255));
        assertOnyx(OnyxJadeMaterials.ONYX_BLACK, "onyx_black", new RgbaColor(50, 50, 50, 255));
    }

    private static void assertOnyx(Material material, String path, RgbaColor color) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)),
            material.components()
        );
        assertCommonForms(material);
        assertTrue(material.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE));
    }

    private static void assertCommonForms(Material material) {
        assertTrue(material.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(material.hasTag(MaterialTags.DUST_FORMS));
        assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
        assertFalse(material.hasTag(MaterialTags.INGOT_FORMS));
    }
}
