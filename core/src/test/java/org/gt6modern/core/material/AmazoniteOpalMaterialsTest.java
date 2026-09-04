// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/** Literal oracle for MT.java L1429/L1431 and the generated T120 catalog. */
class AmazoniteOpalMaterialsTest {
    @Test
    void identitiesColorsThermalsAndCompositionsMatchLegacyIdOrder() {
        assertEquals(
            List.of("opal", "amazonite"),
            AmazoniteOpalMaterials.values().stream()
                .map(material -> material.id().value().path()).toList()
        );
        assertMaterial(
            AmazoniteOpalMaterials.OPAL,
            new RgbaColor(0, 0, 255, 127),
            List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1))
        );
        assertMaterial(
            AmazoniteOpalMaterials.AMAZONITE,
            new RgbaColor(71, 241, 170, 255),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
                new MaterialComponent(MaterialId.gt6Modern("potassium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
            )
        );
    }

    @Test
    void modeledCapabilitiesExposeOnlyTheReviewedVgeForms() {
        Set<MaterialTag> expectedTags = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        );
        for (Material material : AmazoniteOpalMaterials.values()) {
            assertEquals(expectedTags, material.tags(), material.id().toString());
            assertEquals(
                List.of(
                    "crushed", "crushed_tiny", "dust", "dust_div72", "ore",
                    "small_dust", "tiny_dust"
                ),
                StarterMaterialForms.createRegistry().values().stream()
                    .filter(form -> form.supports(material))
                    .map(form -> form.id().value().path())
                    .toList()
            );
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
            assertFalse(material.hasTag(MaterialTags.INGOT_FORMS));
        }
    }

    @Test
    void generatedCatalogLocksTextureDyeFlagAndLegacyVoltzFacts() {
        MaterialCatalog catalog = MaterialCatalog.loadDefault();
        MaterialCatalogEntry opal = catalog.resolveLegacySymbol("MT.Opal").orElseThrow();
        MaterialCatalogEntry amazonite = catalog.resolveLegacySymbol("MT.Amazonite").orElseThrow();

        assertEquals("8312", opal.legacyId());
        assertEquals("valgemelec", opal.factory());
        assertTrue(opal.factoryArgumentExpressions().contains("SET_OPAL"));
        assertTrue(opal.factoryArgumentExpressions().contains("RANDOM_SMALL_GEM_ORE"));
        assertTrue(opal.propertyCallExpressions().contains("lens(DYE_INDEX_Blue)"));

        assertEquals("8417", amazonite.legacyId());
        assertEquals("valgemelec", amazonite.factory());
        assertTrue(amazonite.factoryArgumentExpressions().contains("SET_LAPIS"));
        assertTrue(amazonite.factoryArgumentExpressions().contains("RANDOM_SMALL_GEM_ORE"));
        assertTrue(amazonite.factoryArgumentExpressions().contains("MD.VOLTZ"));
        assertTrue(amazonite.propertyCallExpressions().contains("lens(DYE_INDEX_Green)"));
    }

    private static void assertMaterial(
        Material material,
        RgbaColor color,
        List<MaterialComponent> components
    ) {
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(components, material.components());
    }
}
