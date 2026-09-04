// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127G task 4 (D089): the vein-role material family is locked to the T120 material
 * catalog — legacy identities by legacySymbol, mcfg/uumMcfg compositions, RGBA factory
 * arguments and legacy heat() semantics (single-argument boiling = 2x, 1000/3000
 * defaults, C.mBoilingPoint = 4300 per D087). Spot checks mirror the pinned MT.java
 * definitions named in the comments.
 */
class LargeVeinMaterialsTest {
    @Test
    void allSeventyOneVeinRoleMaterialsAreRegisteredWithOreForms() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        Set<String> oreProcessing = Set.of(
            "apatite", "zircon", "pyrolusite", "magnesium_carbonate",
            "sperrylite", "molybdenite", "cobaltite", "cinnabar"
        );
        for (Material material : LargeVeinMaterials.values()) {
            assertEquals(material, registry.get(material.id()).orElseThrow());
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS), material.id().toString());
            assertEquals(
                oreProcessing.contains(material.id().value().path()),
                material.hasTag(MaterialTags.ORE_PROCESSING),
                material.id().toString()
            );
        }
        assertEquals(71, LargeVeinMaterials.values().size());
    }

    @Test
    void diamondMirrorsMtDiamond() {
        // MT.Diamond, MT.java L1358: diamond(8300, "Diamond", 200, 255, 255,
        // DYE_INDEX_White).uumMcfg(1, C 4*U).setDensity(3.53).heat(4200, C.mBoilingPoint).
        assertEquals(MaterialKind.ALLOY, LargeVeinMaterials.DIAMOND.kind());
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 4)),
            LargeVeinMaterials.DIAMOND.components()
        );
        assertEquals(4200, LargeVeinMaterials.DIAMOND.thermalProperties().meltingPointKelvin());
        assertEquals(4300, LargeVeinMaterials.DIAMOND.thermalProperties().boilingPointKelvin());
        assertEquals(new RgbaColor(200, 255, 255, 255), LargeVeinMaterials.DIAMOND.solidColor());
    }

    @Test
    void singleArgumentHeatCallsDoubleTheBoilingPoint() {
        // MT.OREMATS.Barite, MT.java L3722: heat(1853) -> 1853/3706.
        assertEquals(1853, LargeVeinMaterials.BARITE.thermalProperties().meltingPointKelvin());
        assertEquals(3706, LargeVeinMaterials.BARITE.thermalProperties().boilingPointKelvin());
        // MT.OREMATS.Stibnite, MT.java L3712: heat(823) -> 823/1646.
        assertEquals(823, LargeVeinMaterials.STIBNITE.thermalProperties().meltingPointKelvin());
        assertEquals(1646, LargeVeinMaterials.STIBNITE.thermalProperties().boilingPointKelvin());
    }

    @Test
    void oreMatSpotChecksMirrorThePinnedDefinitions() {
        // MT.OREMATS.Galena, MT.java L3717: uumMcfg(0, Pb 3U, Ag 3U, S 2U).
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("lead"), 3),
                new MaterialComponent(MaterialId.gt6Modern("silver"), 3),
                new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
            ),
            LargeVeinMaterials.GALENA.components()
        );
        // MT.MnO2 "Pyrolusite", MT.java L1090: uumMcfg(1, Mn 1U, O 2U),
        // heat(808, 2334), MAGNETIC_PASSIVE.
        assertEquals(808, LargeVeinMaterials.PYROLUSITE.thermalProperties().meltingPointKelvin());
        assertEquals(2334, LargeVeinMaterials.PYROLUSITE.thermalProperties().boilingPointKelvin());
        assertTrue(LargeVeinMaterials.PYROLUSITE.hasTag(MaterialTags.MAGNETIC_PASSIVE));
        // MT.OREMATS.Coltan, MT.java L3746: setMcfg(0, Tantalite 1U, Columbite 1U).
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("tantalite"), 1),
                new MaterialComponent(MaterialId.gt6Modern("columbite"), 1)
            ),
            LargeVeinMaterials.COLTAN.components()
        );
    }

    @Test
    void gemSpotChecksKeepFactoryColorsAndCompositions() {
        // MT.Peridot, MT.java L1435: valgemelec(8311, ..., 150, 255, 150, 127, ...).
        assertEquals(new RgbaColor(150, 255, 150, 127), LargeVeinMaterials.PERIDOT.solidColor());
        // MT.BlueSapphire, MT.java L1382: sapphire(8328, ..., 100, 100, 200, ...),
        // uumMcfg(6, Al2O3 5*U, Fe 1*U).
        assertEquals(new RgbaColor(100, 100, 200, 255), LargeVeinMaterials.BLUE_SAPPHIRE.solidColor());
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
                new MaterialComponent(MaterialId.gt6Modern("iron"), 1)
            ),
            LargeVeinMaterials.BLUE_SAPPHIRE.components()
        );
        // MT.OREMATS.Monazite, MT.java L1626: setMcfg(0, RareEarth 1U, PO4 1U).
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("rare_earth"), 1),
                new MaterialComponent(MaterialId.gt6Modern("phosphate"), 1)
            ),
            LargeVeinMaterials.MONAZITE.components()
        );
    }

    @Test
    void thoriumIsTheOnlyElementInFamily() {
        // MT.Th, MT.java L480: actinide(900, "Thorium", "Th", 90, 142, 2115, 5061,
        // 11.72, SET_RAD, 0, 30, 0).
        assertEquals(MaterialKind.ELEMENT, LargeVeinMaterials.THORIUM.kind());
        assertEquals(
            new ElementStats("Th", 90, 142),
            LargeVeinMaterials.THORIUM.elementStats().orElseThrow()
        );
        assertEquals(2115, LargeVeinMaterials.THORIUM.thermalProperties().meltingPointKelvin());
        assertEquals(5061, LargeVeinMaterials.THORIUM.thermalProperties().boilingPointKelvin());
        assertEquals(new RgbaColor(0, 30, 0, 255), LargeVeinMaterials.THORIUM.solidColor());
        assertTrue(LargeVeinMaterials.THORIUM.hasTag(MaterialTags.METAL));
        assertTrue(LargeVeinMaterials.THORIUM.hasTag(MaterialTags.INGOT_FORMS));
        for (Material material : LargeVeinMaterials.values()) {
            if (material != LargeVeinMaterials.THORIUM) {
                assertEquals(
                    MaterialKind.ALLOY,
                    material.kind(),
                    material.id().toString()
                );
            }
        }
    }
}
