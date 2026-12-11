// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * T127G task 7 (D093): the 8 stone-layer rock identities locked verbatim to
 * the T120 catalog / legacy MT.java definitions cited per entry in
 * {@link StoneLayerMaterials}.
 */
class StoneLayerMaterialsTest {

    @Test
    void basaltMatchesLegacyStonecentDefinition() {
        // MT.java L3819: stonecent(8505, "Basalt", 60, 50, 50, 255, ...)
        // .setMcfg(0, Peridot 1U, CaCO3 3U, Flint 8U, DarkAsh 4U).heat(1673)
        Material basalt = StoneLayerMaterials.BASALT;
        assertEquals(MaterialId.gt6Modern("basalt"), basalt.id());
        assertEquals(MaterialKind.ALLOY, basalt.kind());
        // heat(1673) -> boiling 2*1673 (OreDictMaterial.java L906-913).
        assertEquals(1673, basalt.thermalProperties().meltingPointKelvin());
        assertEquals(3346, basalt.thermalProperties().boilingPointKelvin());
        assertEquals(new RgbaColor(60, 50, 50, 255), basalt.solidColor());
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("peridot"), 1),
                new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 3),
                new MaterialComponent(MaterialId.gt6Modern("flint"), 8),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 4)
            ),
            basalt.components()
        );
    }

    @Test
    void marbleAndLimestoneMatchLegacyStonecentDefinitions() {
        // MT.java L3820: stonecent(8506, "Marble", 200,200,200,255)
        // .setMcfg(0, Mg 1U, CaCO3 7U) - no heat() -> 1000/3000 defaults.
        Material marble = StoneLayerMaterials.MARBLE;
        assertEquals(MaterialKind.ALLOY, marble.kind());
        assertEquals(new ThermalProperties(1000, 3000), marble.thermalProperties());
        assertEquals(new RgbaColor(200, 200, 200, 255), marble.solidColor());
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
                new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 7)
            ),
            marble.components()
        );
        // MT.java L3821: stonecent(9189, "Limestone", 230,200,130,255)
        // .setMcfg(0, CaCO3 1U) - BETWEENLANDS flag not modeled.
        Material limestone = StoneLayerMaterials.LIMESTONE;
        assertEquals(MaterialKind.ALLOY, limestone.kind());
        assertEquals(new RgbaColor(230, 200, 130, 255), limestone.solidColor());
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 1)),
            limestone.components()
        );
    }

    @Test
    void threeGranitesShareTheLegacyCompositionTriple() {
        // MT.java L3829/L3830/L3831: identical setMcfg(Biotite 1U,
        // PotassiumFeldspar 1U, Flint 1U) with heat(1500) -> 3000.
        List<MaterialComponent> expected = List.of(
            new MaterialComponent(MaterialId.gt6Modern("biotite"), 1),
            new MaterialComponent(MaterialId.gt6Modern("potassium_feldspar"), 1),
            new MaterialComponent(MaterialId.gt6Modern("flint"), 1)
        );
        Material red = StoneLayerMaterials.GRANITE_RED;
        Material black = StoneLayerMaterials.GRANITE_BLACK;
        Material granite = StoneLayerMaterials.GRANITE;
        assertEquals(new RgbaColor(160, 60, 70, 255), red.solidColor());
        assertEquals(new RgbaColor(20, 20, 20, 255), black.solidColor());
        assertEquals(new RgbaColor(160, 120, 130, 255), granite.solidColor());
        for (Material material : List.of(red, black, granite)) {
            assertEquals(MaterialKind.ALLOY, material.kind());
            assertEquals(new ThermalProperties(1500, 3000), material.thermalProperties());
            assertEquals(expected, material.components());
        }
    }

    @Test
    void andesiteAndDioriteAreCompositionFreeSimpleStones() {
        // MT.java L3832/L3833: plain stone() factory, no setMcfg.
        Material andesite = StoneLayerMaterials.ANDESITE;
        Material diorite = StoneLayerMaterials.DIORITE;
        assertEquals(MaterialKind.SIMPLE, andesite.kind());
        assertEquals(MaterialKind.SIMPLE, diorite.kind());
        assertEquals(new RgbaColor(191, 191, 191, 255), andesite.solidColor());
        assertEquals(new RgbaColor(240, 240, 240, 255), diorite.solidColor());
        assertTrue(andesite.components().isEmpty());
        assertTrue(diorite.components().isEmpty());
    }

    @Test
    void rocksCarryNoFormTagsAndDoNotLeakIntoTheOreBlockFamily() {
        // D093: this batch registers only world-generation stone blocks; no
        // ORE_FORMS/DUST_FORMS capability is granted, so no ore/dust items or
        // tracked audit ore blocks are derived from the rocks.
        for (Material material : StoneLayerMaterials.values()) {
            assertTrue(material.tags().isEmpty(), material.id()::toString);
            assertFalse(material.hasTag(MaterialTags.ORE_FORMS), material.id()::toString);
        }
        assertEquals(8, StoneLayerMaterials.values().size());
    }
}
