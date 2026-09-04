// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/** Literal oracle for the MT.java L213/L1409-L1411 Tiger-Eye-A slice. */
class TigerEyeAMaterialsTest {
    private static final List<MaterialComponent> SIO2 = List.of(
        new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
    );

    @Test
    void legacyIdsCanonicalPathsAliasesAndTextureFamilyAreExact() {
        assertEquals(
            List.of(8430, 8431, 8432),
            TigerEyeAMaterials.entries().stream()
                .map(TigerEyeAMaterials.LegacyEntry::legacyId).toList()
        );
        assertEquals(
            List.of("TigerEyeYellow", "TigerEyeGreen", "TigerEyeRed"),
            TigerEyeAMaterials.entries().stream()
                .map(TigerEyeAMaterials.LegacyEntry::legacySymbol).toList()
        );
        assertEquals(
            List.of("YellowTigerEye", "GreenTigerEye", "RedTigerEye"),
            TigerEyeAMaterials.entries().stream()
                .map(TigerEyeAMaterials.LegacyEntry::legacyAlias).toList()
        );
        assertTrue(TigerEyeAMaterials.entries().stream()
            .allMatch(entry -> entry.legacyTextureSet().equals("SET_GLASS")));
        assertEquals(
            List.of("tiger_eye", "cat_s_eye", "dragon_eye"),
            TigerEyeAMaterials.values().stream()
                .map(material -> material.id().value().path()).toList()
        );
    }

    @Test
    void colorsThermalsCompositionAndMinimalTagsMatchTheFactory() {
        Map<String, RgbaColor> colors = Map.of(
            "tiger_eye", new RgbaColor(142, 116, 61, 200),
            "cat_s_eye", new RgbaColor(77, 116, 81, 200),
            "dragon_eye", new RgbaColor(164, 95, 83, 200)
        );
        Set<MaterialTag> tags = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        );
        for (Material material : TigerEyeAMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind(), material.id().toString());
            assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
            assertEquals(colors.get(material.id().value().path()), material.solidColor());
            assertEquals(SIO2, material.components());
            assertEquals(tags, material.tags());
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
            assertEquals(
                List.of(
                    "crushed", "crushed_tiny", "dust", "dust_div72", "ore",
                    "small_dust", "tiny_dust"
                ),
                supportedForms(material)
            );
        }
    }

    @Test
    void allThreeMaterialsAreRegistered() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (Material material : TigerEyeAMaterials.values()) {
            assertEquals(material, registry.require(material.id()));
        }
    }

    private static List<String> supportedForms(Material material) {
        return StarterMaterialForms.createRegistry().values().stream()
            .filter(form -> form.supports(material))
            .map(form -> form.id().value().path())
            .toList();
    }
}
