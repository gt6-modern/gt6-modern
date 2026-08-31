// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class WarmJasperMaterialsTest {
    @Test
    void identitiesColorsAndLegacyAliasAreLocked() {
        assertSame(WarmJasperMaterials.RED, WarmJasperMaterials.JASPER);
        assertJasper(WarmJasperMaterials.RED, "red_jasper", 200, 80, 80);
        assertJasper(WarmJasperMaterials.OCEAN, "ocean_jasper", 139, 115, 86);
        assertJasper(WarmJasperMaterials.RAINFOREST, "rainforest_jasper", 129, 123, 55);
        assertEquals(
            List.of("red_jasper", "ocean_jasper", "rainforest_jasper"),
            WarmJasperMaterials.values().stream().map(material -> material.id().value().path()).toList()
        );
    }

    @Test
    void factoryCompositionAndMinimalModernCapabilitiesAreLocked() {
        for (Material material : WarmJasperMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind());
            assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
            assertEquals(
                List.of(
                    new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 2),
                    new MaterialComponent(StarterMaterials.IRON_ID, 1)
                ),
                material.components()
            );
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS));
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS));
            assertTrue(material.hasTag(MaterialTags.DECOMPOSABLE));
            assertFalse(material.hasTag(MaterialTags.INGOT_FORMS));
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
            assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE));
        }
    }

    private static void assertJasper(
        Material material,
        String path,
        int red,
        int green,
        int blue
    ) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(new RgbaColor(red, green, blue, 150), material.solidColor());
    }
}
