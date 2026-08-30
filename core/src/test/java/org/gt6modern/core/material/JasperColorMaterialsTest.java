// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Independent literal locks for legacy Jasper ids 8427-8429. */
class JasperColorMaterialsTest {
    @Test
    void catalogKeepsLegacyIdOrderAndExactColors() {
        assertEquals(
            List.of("blue_jasper", "green_jasper", "yellow_jasper"),
            JasperColorMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
        assertEquals(
            List.of(
                new RgbaColor(60, 124, 151, 150),
                new RgbaColor(91, 131, 108, 150),
                new RgbaColor(156, 128, 39, 150)
            ),
            JasperColorMaterials.values().stream().map(Material::solidColor).toList()
        );
    }

    @Test
    void factoryChainCompositionAndMinimalCapabilitiesArePreserved() {
        List<MaterialComponent> expectedComposition = List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 2),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1)
        );
        for (Material material : JasperColorMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind(), material.id().toString());
            assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
            assertEquals(expectedComposition, material.components(), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DECOMPOSABLE), material.id().toString());

            // The focused VGE surface is intentionally minimal.
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING), material.id().toString());
            assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE), material.id().toString());
            assertFalse(material.hasTag(MaterialTags.INGOT_FORMS), material.id().toString());
            assertFalse(material.hasTag(MaterialTags.MOLTEN), material.id().toString());
        }
    }

    @Test
    void starterRegistryOwnsAllThreeBatchMaterials() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (Material expected : JasperColorMaterials.values()) {
            assertEquals(expected, registry.require(expected.id()));
        }
    }
}
