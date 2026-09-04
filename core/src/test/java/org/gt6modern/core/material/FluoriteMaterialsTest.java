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

/** Literal oracle for MT.java L215 and L1109-L1118. */
class FluoriteMaterialsTest {
    private static final List<MaterialComponent> CAF2 = List.of(
        new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
        new MaterialComponent(MaterialId.gt6Modern("fluorine"), 2)
    );

    @Test
    void identitiesColorsThermalsAndCompositionMatchLegacyIdOrder() {
        Map<String, RgbaColor> expected = Map.ofEntries(
            Map.entry("red_fluorite", new RgbaColor(226, 56, 65, 255)),
            Map.entry("pink_fluorite", new RgbaColor(226, 117, 148, 255)),
            Map.entry("blue_fluorite", new RgbaColor(88, 172, 180, 255)),
            Map.entry("green_fluorite", new RgbaColor(37, 168, 35, 255)),
            Map.entry("black_fluorite", new RgbaColor(48, 48, 48, 255)),
            Map.entry("white_fluorite", new RgbaColor(180, 180, 180, 255)),
            Map.entry("yellow_fluorite", new RgbaColor(206, 182, 80, 255)),
            Map.entry("orange_fluorite", new RgbaColor(255, 189, 88, 255)),
            Map.entry("magenta_fluorite", new RgbaColor(204, 88, 255, 255)),
            Map.entry("fluorite", new RgbaColor(225, 185, 140, 255))
        );
        assertEquals(List.of(
            "red_fluorite", "pink_fluorite", "blue_fluorite", "green_fluorite",
            "black_fluorite", "white_fluorite", "yellow_fluorite", "orange_fluorite",
            "magenta_fluorite", "fluorite"
        ), FluoriteMaterials.values().stream()
            .map(material -> material.id().value().path()).toList());
        for (Material material : FluoriteMaterials.values()) {
            assertEquals(MaterialKind.ALLOY, material.kind(), material.id().toString());
            assertEquals(new ThermalProperties(1633, 3266), material.thermalProperties());
            assertEquals(expected.get(material.id().value().path()), material.solidColor());
            assertEquals(CAF2, material.components());
        }
    }

    @Test
    void modeledCapabilitiesAndStarterFormsAreExact() {
        Set<MaterialTag> common = Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE,
            MaterialTags.MORTAR_GRINDABLE
        );
        for (Material material : FluoriteMaterials.values().subList(0, 9)) {
            Set<MaterialTag> expectedTags = material.equals(FluoriteMaterials.BLACK)
                ? Set.of(
                    MaterialTags.ORE_FORMS,
                    MaterialTags.ORE_PROCESSING,
                    MaterialTags.DUST_FORMS,
                    MaterialTags.DECOMPOSABLE,
                    MaterialTags.MORTAR_GRINDABLE
                )
                : common;
            assertEquals(expectedTags, material.tags(), material.id().toString());
            assertEquals(
                material.equals(FluoriteMaterials.BLACK)
                    ? List.of(
                        "crushed", "crushed_centrifuged", "crushed_centrifuged_tiny",
                        "crushed_purified", "crushed_purified_tiny", "crushed_tiny",
                        "dust", "dust_div72", "ore", "small_dust", "tiny_dust"
                    )
                    : List.of(
                        "crushed", "crushed_tiny", "dust", "dust_div72", "ore",
                        "small_dust", "tiny_dust"
                    ),
                supportedForms(material)
            );
        }
        assertEquals(
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.INGOT_FORMS,
                MaterialTags.DECOMPOSABLE,
                MaterialTags.MOLTEN,
                MaterialTags.MORTAR_GRINDABLE
            ),
            FluoriteMaterials.FLUORITE.tags()
        );
        assertEquals(
            List.of(
                "crushed", "crushed_tiny", "dust", "dust_div72", "ingot", "nugget",
                "ore", "small_dust", "tiny_dust"
            ),
            supportedForms(FluoriteMaterials.FLUORITE)
        );
        for (Material material : FluoriteMaterials.values()) {
            assertEquals(
                material.equals(FluoriteMaterials.BLACK),
                material.hasTag(MaterialTags.ORE_PROCESSING),
                material.id().toString()
            );
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
        }
    }

    private static List<String> supportedForms(Material material) {
        return StarterMaterialForms.createRegistry().values().stream()
            .filter(form -> form.supports(material))
            .map(form -> form.id().value().path())
            .toList();
    }
}
