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

/** Literal oracle for the pinned MT.java Aventurine factory L214 and ids 8449-8451. */
class AventurineBMaterialsTest {
    private static final List<MaterialComponent> SIO2 = List.of(
        new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
    );

    @Test
    void identitiesColorsThermalsAndCompositionMatchLegacyIdOrder() {
        Map<String, RgbaColor> expected = Map.of(
            "black_aventurine", new RgbaColor(50, 50, 50, 200),
            "blue_aventurine", new RgbaColor(67, 103, 138, 200),
            "red_aventurine", new RgbaColor(116, 46, 33, 200)
        );
        assertEquals(
            List.of("black_aventurine", "blue_aventurine", "red_aventurine"),
            AventurineBMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
        for (Material material : AventurineBMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind(), material.id().toString());
            assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
            assertEquals(expected.get(material.id().value().path()), material.solidColor());
            assertEquals(SIO2, material.components());
        }
    }

    @Test
    void modeledCapabilitiesAndStarterFormsAreTheMinimalReviewedSlice() {
        Set<MaterialTag> expectedTags = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        );
        for (Material material : AventurineBMaterials.values()) {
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
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS));
            assertFalse(material.hasTag(MaterialTags.ORE_PROCESSING));
            assertFalse(material.hasTag(MaterialTags.MORTAR_GRINDABLE));
        }
    }
}
