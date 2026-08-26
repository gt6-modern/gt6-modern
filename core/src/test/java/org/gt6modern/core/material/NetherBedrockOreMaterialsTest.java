// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-I2 (D100): the five still-missing pure-Nether bedrock primaries
 * locked to the T120 material catalog (migration/generated/material-catalog.json
 * by legacySymbol; MT.java lines cited per entry in NetherBedrockOreMaterials).
 */
class NetherBedrockOreMaterialsTest {
    @Test
    void catalogIsCompleteAndOrdered() {
        assertEquals(
            List.of("void_quartz", "glowstone", "gloomstone", "nether_quartz", "firestone"),
            NetherBedrockOreMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
        for (Material material : NetherBedrockOreMaterials.values()) {
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS), material.id().toString());
            assertFalse(
                material.hasTag(MaterialTags.ORE_PROCESSING),
                material.id().toString()
            );
        }
    }

    @Test
    void quartzFamilyIsVerbatim() {
        // MT.java L1555: quartz(8457, "Void Quartz", 183,120,212,255)
        // .uumMcfg(0, SiO2, 1*U); no heat() -> defaults.
        assertQuartz(NetherBedrockOreMaterials.VOID_QUARTZ, "void_quartz",
            new RgbaColor(183, 120, 212, 255));
        // MT.java L1554: quartz(8346, "Nether Quartz", 230,210,210,255)
        // .uumMcfg(0, SiO2, 1*U); no heat() -> defaults.
        assertQuartz(NetherBedrockOreMaterials.NETHER_QUARTZ, "nether_quartz",
            new RgbaColor(230, 210, 210, 255));
    }

    @Test
    void glowstoneFamilyIsVerbatim() {
        // MT.java L1544: glowstone(8341, 255,255,0,255)
        // .uumMcfg(0, Phosphorite 5*U, Au 3*U, SiO2 1*U, He 1*U).heat(500,600)
        for (Material material : List.of(
            NetherBedrockOreMaterials.GLOWSTONE,
            NetherBedrockOreMaterials.GLOOMSTONE
        )) {
            assertEquals(MaterialKind.ALLOY, material.kind());
            assertEquals(new ThermalProperties(500, 600), material.thermalProperties());
            assertEquals(List.of(
                new MaterialComponent(MaterialId.gt6Modern("phosphorite"), 5),
                new MaterialComponent(MaterialId.gt6Modern("gold"), 3),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1),
                new MaterialComponent(MaterialId.gt6Modern("helium"), 1)
            ), material.components());
        }
        // MT.java L1544 Glowstone SET_REDSTONE 255,255,0,255.
        assertEquals(new RgbaColor(255, 255, 0, 255), NetherBedrockOreMaterials.GLOWSTONE.solidColor());
        // MT.java L1550 Gloomstone 19,250,255,255.
        assertEquals(new RgbaColor(19, 250, 255, 255), NetherBedrockOreMaterials.GLOOMSTONE.solidColor());
    }

    @Test
    void firestoneIsVerbatim() {
        // MT.java L1537: create(8342, "Firestone", 200,20,0,255)
        // .heat(3000,3700); no composition modeled this batch.
        Material firestone = NetherBedrockOreMaterials.FIRESTONE;
        assertEquals("firestone", firestone.id().value().path());
        assertEquals(MaterialKind.SIMPLE, firestone.kind());
        assertEquals(new ThermalProperties(3000, 3700), firestone.thermalProperties());
        assertEquals(new RgbaColor(200, 20, 0, 255), firestone.solidColor());
        assertTrue(firestone.components().isEmpty());
    }

    private static void assertQuartz(Material material, String path, RgbaColor color) {
        assertEquals(path, material.id().value().path());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        ), material.components());
    }
}
