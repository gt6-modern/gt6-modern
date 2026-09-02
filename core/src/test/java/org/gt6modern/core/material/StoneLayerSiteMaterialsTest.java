// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/** T120 catalog and T127B form locks for T127G-MAT-STONE-SITES. */
class StoneLayerSiteMaterialsTest {
    private static final List<Material> SITE_MATERIALS = List.of(
        StoneLayerOreMaterials.BROMARGYRITE,
        StoneLayerOreMaterials.DIOPTASE,
        StoneLayerOreMaterials.DOLOMITE,
        StoneLayerOreMaterials.PHOSPHORITE,
        StoneLayerOreMaterials.RED_PHOSPHORUS,
        StoneLayerOreMaterials.ALEXANDRITE
    );

    @Test
    void catalogOrderAddsOnlyTheSixNonFluoriteIdentities() {
        assertEquals(
            List.of(
                "gt6modern:bromargyrite",
                "gt6modern:dioptase",
                "gt6modern:dolomite",
                "gt6modern:phosphorite",
                "gt6modern:red_phosphorus",
                "gt6modern:alexandrite"
            ),
            StoneLayerOreMaterials.values().stream()
                .skip(13)
                .map(material -> material.id().toString())
                .toList()
        );
        assertEquals(19, StoneLayerOreMaterials.values().size());
        assertFalse(StoneLayerOreMaterials.values().stream()
            .anyMatch(material -> material.id().equals(MaterialId.gt6Modern("white_fluorite"))));
    }

    @Test
    void siteOnlySmallCarrierSetExcludesTheFlagBackedDioptase() {
        assertEquals(
            Set.of(
                StoneLayerOreMaterials.BROMARGYRITE.id(),
                StoneLayerOreMaterials.DOLOMITE.id(),
                StoneLayerOreMaterials.PHOSPHORITE.id(),
                StoneLayerOreMaterials.RED_PHOSPHORUS.id(),
                StoneLayerOreMaterials.ALEXANDRITE.id()
            ),
            StoneLayerOreMaterials.siteOnlySmallCarrierIds()
        );
        assertFalse(StoneLayerOreMaterials.siteOnlySmallCarrierIds()
            .contains(StoneLayerOreMaterials.DIOPTASE.id()));
    }

    @Test
    void exactLegacyColorsThermalsComponentsAndCapabilitiesAreLocked() {
        assertMaterial(
            StoneLayerOreMaterials.BROMARGYRITE,
            new RgbaColor(90, 45, 10, 255),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.MORTAR_GRINDABLE,
                MaterialTags.DECOMPOSABLE
            ),
            component("silver", 1), component("bromine", 1)
        );
        assertMaterial(
            StoneLayerOreMaterials.DIOPTASE,
            new RgbaColor(0, 180, 180, 127),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
            component("silicon_dioxide", 3), component("copper", 1),
            component("oxygen", 1), component("water", 3)
        );
        assertMaterial(
            StoneLayerOreMaterials.DOLOMITE,
            new RgbaColor(225, 205, 205, 255),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.MORTAR_GRINDABLE,
                MaterialTags.DECOMPOSABLE,
                MaterialTags.FURNACE_SMELTABLE
            ),
            component("calcite", 1), component("magnesium_carbonate", 1)
        );
        assertMaterial(
            StoneLayerOreMaterials.PHOSPHORITE,
            new RgbaColor(50, 50, 65, 255),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.MORTAR_GRINDABLE,
                MaterialTags.DECOMPOSABLE
            ),
            component("calcium", 5), component("phosphate", 3), component("fluorine", 1)
        );
        assertMaterial(
            StoneLayerOreMaterials.RED_PHOSPHORUS,
            new RgbaColor(119, 4, 14, 255),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.MORTAR_GRINDABLE,
                MaterialTags.DECOMPOSABLE
            ),
            component("calcium", 3), component("phosphate", 2)
        );
        assertMaterial(
            StoneLayerOreMaterials.ALEXANDRITE,
            new RgbaColor(200, 255, 170, 127),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
            component("alumina", 1), component("beryllium", 1), component("oxygen", 1)
        );
    }

    @Test
    void reviewedGeneratorSurfaceIsExactlyOreAndDustForms() {
        List<MaterialForm> accepted = List.of(
            StarterMaterialForms.ORE,
            StarterMaterialForms.CRUSHED,
            StarterMaterialForms.CRUSHED_TINY,
            StarterMaterialForms.DUST,
            StarterMaterialForms.SMALL_DUST,
            StarterMaterialForms.TINY_DUST
        );
        List<MaterialForm> rejected = List.of(
            StarterMaterialForms.CRUSHED_PURIFIED,
            StarterMaterialForms.CRUSHED_PURIFIED_TINY,
            StarterMaterialForms.CRUSHED_CENTRIFUGED,
            StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY,
            StarterMaterialForms.INGOT,
            StarterMaterialForms.NUGGET
        );
        for (Material material : SITE_MATERIALS) {
            for (MaterialForm form : accepted) {
                assertTrue(form.supports(material), material.id() + " must support " + form.id());
            }
            for (MaterialForm form : rejected) {
                assertFalse(form.supports(material), material.id() + " must reject " + form.id());
            }
        }
    }

    private static MaterialComponent component(String path, long parts) {
        return new MaterialComponent(MaterialId.gt6Modern(path), parts);
    }

    private static void assertMaterial(
        Material material,
        RgbaColor color,
        Set<MaterialTag> tags,
        MaterialComponent... components
    ) {
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(tags, material.tags());
        assertEquals(List.of(components), material.components());
    }
}
