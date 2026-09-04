// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/** Literal oracle for pinned MT.java L1389-L1390 and the valgemelec chain. */
class SpinelBalasMaterialsTest {
    @Test
    void identitiesColorsThermalsAndCompositionsMatchLegacyIdOrder() {
        assertEquals(
            List.of("balas_ruby", "spinel"),
            SpinelBalasMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
        assertMaterial(
            SpinelBalasMaterials.BALAS_RUBY,
            "balas_ruby",
            new RgbaColor(255, 100, 100, 127),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("chromium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
            )
        );
        assertMaterial(
            SpinelBalasMaterials.SPINEL,
            "spinel",
            new RgbaColor(0, 100, 0, 127),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
                new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
            )
        );
    }

    @Test
    void valgemelecSliceKeepsOnlyTheReviewedModernCapabilities() {
        Set<MaterialTag> expected = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        );
        for (Material material : SpinelBalasMaterials.values()) {
            assertEquals(expected, material.tags(), material.id().toString());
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
            assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE));
        }
    }

    private static void assertMaterial(
        Material material,
        String path,
        RgbaColor color,
        List<MaterialComponent> components
    ) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(components, material.components());
    }
}
