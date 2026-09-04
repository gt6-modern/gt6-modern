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

/** Literal oracle for the {@code tigereye} factory and MT.java L1412-L1414. */
class TigerEyeBMaterialsTest {
    private static final List<MaterialComponent> SIO2 = List.of(
        new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
    );

    @Test
    void identitiesColorsThermalsAndCompositionMatchLegacyIdOrder() {
        Map<String, RgbaColor> expectedColors = Map.of(
            "hawk_s_eye", new RgbaColor(76, 94, 109, 200),
            "black_eye", new RgbaColor(66, 68, 66, 200),
            "tiger_iron", new RgbaColor(106, 86, 66, 200)
        );
        assertEquals(
            List.of("hawk_s_eye", "black_eye", "tiger_iron"),
            TigerEyeBMaterials.values().stream()
                .map(material -> material.id().value().path()).toList()
        );
        for (Material material : TigerEyeBMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind(), material.id().toString());
            assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
            assertEquals(expectedColors.get(material.id().value().path()), material.solidColor());
            assertEquals(SIO2, material.components());
        }
    }

    @Test
    void vgeCapabilitiesAndStarterFormsAreTheMinimalReviewedSet() {
        Set<MaterialTag> expectedTags = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        );
        for (Material material : TigerEyeBMaterials.values()) {
            assertEquals(expectedTags, material.tags(), material.id().toString());
            assertEquals(
                List.of(
                    "crushed", "crushed_tiny", "dust", "dust_div72", "ore",
                    "small_dust", "tiny_dust"
                ),
                StarterMaterialForms.createRegistry().values().stream()
                    .filter(form -> form.supports(material))
                    .map(form -> form.id().value().path()).toList()
            );
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
            assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE));
        }
    }

    @Test
    void t120EvidenceLocksSetGlassDyesAndCompatibilityNames() {
        MaterialCatalog catalog = MaterialCatalog.loadDefault();
        assertCatalogEntry(
            catalog, TigerEyeBMaterials.HAWKS_EYE,
            "MT.TigerEyeBlue", "8433", "DYE_INDEX_Blue", "\"BlueTigerEye\""
        );
        assertCatalogEntry(
            catalog, TigerEyeBMaterials.BLACK_EYE,
            "MT.TigerEyeBlack", "8434", "DYE_INDEX_Black", "\"BlackTigerEye\""
        );
        assertCatalogEntry(
            catalog, TigerEyeBMaterials.TIGER_IRON,
            "MT.TigerIron", "8435", "DYE_INDEX_Yellow", null
        );

        List<MaterialFactoryProfile> profiles = catalog.factoryProfiles("tigereye");
        assertEquals(1, profiles.size());
        String source = profiles.getFirst().normalizedSource();
        assertTrue(source.contains("SET_GLASS"));
        assertTrue(source.contains("aR, aG, aB,200"));
        assertTrue(source.contains("RANDOM_SMALL_GEM_ORE"));
        assertTrue(source.contains("uumMcfg( 0, SiO2, 1*U)"));
    }

    private static void assertCatalogEntry(
        MaterialCatalog catalog,
        Material material,
        String symbol,
        String legacyId,
        String dye,
        String compatibilityName
    ) {
        MaterialCatalogEntry entry = catalog.get(material.id()).orElseThrow();
        assertEquals(symbol, entry.legacySymbol());
        assertEquals(legacyId, entry.legacyId());
        assertTrue(entry.factoryArgumentExpressions().contains(dye));
        if (compatibilityName != null) {
            assertTrue(entry.factoryArgumentExpressions().contains(compatibilityName));
        }
    }
}
