// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/** Independent literal locks for legacy ids 8446-8448. */
class AventurineAMaterialsTest {
    @Test
    void valuesPreserveLegacyIdOrderAndLiteralProperties() {
        assertAventurine(AventurineAMaterials.BROWN, "brown_aventurine", 185, 110, 35);
        assertAventurine(AventurineAMaterials.YELLOW, "yellow_aventurine", 200, 179, 121);
        assertAventurine(AventurineAMaterials.GREEN, "green_aventurine", 66, 189, 133);

        assertEquals(
            List.of(
                MaterialId.gt6Modern("brown_aventurine"),
                MaterialId.gt6Modern("yellow_aventurine"),
                MaterialId.gt6Modern("green_aventurine")
            ),
            AventurineAMaterials.values().stream().map(Material::id).toList()
        );
    }

    @Test
    void factoryMetadataKeepsGlassDyesAndGreenAlias() {
        assertEquals("SET_GLASS", AventurineAMaterials.LEGACY_TEXTURE_SET);
        assertEquals(List.of("brown", "yellow", "green"), AventurineAMaterials.LEGACY_DYE_ORDER);
        assertEquals(
            Map.of("Aventurine", MaterialId.gt6Modern("green_aventurine")),
            AventurineAMaterials.LEGACY_ALIASES
        );
    }

    @Test
    void onlyTheSixMinimumOreAndDustFormsAreEnabled() {
        Set<String> forms = StarterMaterialForms.createRegistry().values().stream()
            .filter(form -> form.supports(AventurineAMaterials.BROWN))
            .map(MaterialForm::id)
            .map(id -> id.value().path())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        assertEquals(
            Set.of(
                "ore", "crushed", "crushed_tiny", "dust", "dust_div72",
                "small_dust", "tiny_dust"
            ),
            forms
        );
        assertFalse(AventurineAMaterials.BROWN.hasTag(MaterialTags.ORE_PROCESSING));
        assertFalse(AventurineAMaterials.BROWN.hasTag(MaterialTags.MORTAR_GRINDABLE));
    }

    private static void assertAventurine(
        Material material,
        String path,
        int red,
        int green,
        int blue
    ) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(new RgbaColor(red, green, blue, 200), material.solidColor());
        assertEquals(
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
            material.tags()
        );
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)),
            material.components()
        );
    }
}
