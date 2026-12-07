// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

/**
 * T127G coal-system catalog extension (D087): the six coal-family materials are locked to
 * the T120 material catalog (legacySymbol identities; MT.java L1311/L1522/L1523/L1527/
 * L1528/L1646), with compositions as the legacy setMcfg/uumMcfg unit ratios, RGBA factory
 * arguments, and legacy {@code heat()} semantics — {@code MT.Coal}/{@code MT.CoalCoke}
 * resolve {@code C.mBoilingPoint} to 4300 K from the pinned carbon definition
 * (MT.java L392), and materials without {@code heat()} keep the 1000/3000 defaults.
 */
class CoalFamilyMaterialsTest {
    @Test
    void allSixCoalFamilyMaterialsAreRegistered() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (Material material : CoalFamilyMaterials.values()) {
            assertEquals(material, registry.get(material.id()).orElseThrow());
        }
        assertEquals(6, CoalFamilyMaterials.values().size());
    }

    @Test
    void coalAndCoalCokeAreCarbonWithTheLegacyThermalPair() {
        // MT.Coal/MT.CoalCoke: uumMcfg(0, C 1U).heat(1700, C.mBoilingPoint); the pinned
        // carbon() definition (MT.java L392) carries boiling 4300 K.
        assertEquals(MaterialKind.ALLOY, CoalFamilyMaterials.COAL.kind());
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 1)),
            CoalFamilyMaterials.COAL.components()
        );
        assertEquals(new ThermalProperties(1700, 4300), CoalFamilyMaterials.COAL.thermalProperties());
        assertEquals(new RgbaColor(70, 70, 70, 255), CoalFamilyMaterials.COAL.solidColor());
        assertEquals(new ThermalProperties(1700, 4300), CoalFamilyMaterials.COAL_COKE.thermalProperties());
        assertEquals(new RgbaColor(140, 140, 170, 255), CoalFamilyMaterials.COAL_COKE.solidColor());
        assertEquals(
            List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 1)),
            CoalFamilyMaterials.COAL_COKE.components()
        );
    }

    @Test
    void ligniteFamilyCarriesTheDividerSevenCompositionAndDefaultThermal() {
        // MT.Lignite: setMcfg(7, C 2U, H2O 4U, DarkAsh 1U), no heat() -> 1000/3000.
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("carbon"), 2),
                new MaterialComponent(MaterialId.gt6Modern("water"), 4),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 1)
            ),
            CoalFamilyMaterials.LIGNITE.components()
        );
        assertEquals(new ThermalProperties(1000, 3000), CoalFamilyMaterials.LIGNITE.thermalProperties());
        assertEquals(new RgbaColor(100, 70, 70, 255), CoalFamilyMaterials.LIGNITE.solidColor());
        // MT.LigniteCoke: setMcfg(7, C 2U, DarkAsh 1U), no heat() -> 1000/3000.
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("carbon"), 2),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 1)
            ),
            CoalFamilyMaterials.LIGNITE_COKE.components()
        );
        assertEquals(new ThermalProperties(1000, 3000), CoalFamilyMaterials.LIGNITE_COKE.thermalProperties());
        assertEquals(new RgbaColor(140, 100, 100, 255), CoalFamilyMaterials.LIGNITE_COKE.solidColor());
    }

    @Test
    void oilshaleAndAsphaltMatchTheirT120Identities() {
        // MT.Oilshale: setMcfg(0, CaCO3 2U, MilkyQuartz 1U, Clay 1U).heat(500, 1000).
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 2),
                new MaterialComponent(MaterialId.gt6Modern("milky_quartz"), 1),
                new MaterialComponent(MaterialId.gt6Modern("clay"), 1)
            ),
            CoalFamilyMaterials.OIL_SHALE.components()
        );
        assertEquals(new ThermalProperties(500, 1000), CoalFamilyMaterials.OIL_SHALE.thermalProperties());
        assertEquals(new RgbaColor(50, 50, 60, 255), CoalFamilyMaterials.OIL_SHALE.solidColor());
        // MT.Asphalt: dust factory with no mcfg and no heat() -> SIMPLE kind, 1000/3000.
        assertEquals(MaterialKind.SIMPLE, CoalFamilyMaterials.ASPHALT.kind());
        assertTrue(CoalFamilyMaterials.ASPHALT.components().isEmpty());
        assertEquals(new ThermalProperties(1000, 3000), CoalFamilyMaterials.ASPHALT.thermalProperties());
        assertEquals(new RgbaColor(88, 88, 99, 255), CoalFamilyMaterials.ASPHALT.solidColor());
    }

    @Test
    void formCapabilitiesFollowTheLegacyFactoryTagFamilies() {
        // Legacy coal() factory: put(G_GEM_ORES, BRITTLE, FLAMMABLE, MORTAR, INGOTS, COAL)
        // plus the DECOMPOSABLE/ELECTROLYSER chain — the migrated rows need nugget/ingot/
        // crushed/crushedTiny inputs, so Coal carries ORE_FORMS + INGOT_FORMS + DUST_FORMS.
        new MaterialFormVariant(CoalFamilyMaterials.COAL, StarterMaterialForms.NUGGET);
        new MaterialFormVariant(CoalFamilyMaterials.COAL, StarterMaterialForms.INGOT);
        new MaterialFormVariant(CoalFamilyMaterials.COAL, StarterMaterialForms.CRUSHED);
        new MaterialFormVariant(CoalFamilyMaterials.COAL, StarterMaterialForms.CRUSHED_TINY);
        new MaterialFormVariant(CoalFamilyMaterials.COAL, StarterMaterialForms.DUST);
        assertTrue(CoalFamilyMaterials.COAL.hasTag(MaterialTags.MORTAR_GRINDABLE));
        assertTrue(CoalFamilyMaterials.COAL.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(CoalFamilyMaterials.COAL_COKE.hasTag(MaterialTags.INGOT_FORMS));
        assertFalse(CoalFamilyMaterials.COAL_COKE.hasTag(MaterialTags.ORE_FORMS));
        // MT.Oilshale (oredustcent = ore + dust + DECOMPOSABLE + CENTRIFUGE) carries both
        // ore families, so all seven migrated Oilshale input forms exist.
        new MaterialFormVariant(CoalFamilyMaterials.OIL_SHALE, StarterMaterialForms.CRUSHED_PURIFIED);
        new MaterialFormVariant(CoalFamilyMaterials.OIL_SHALE, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY);
        assertTrue(CoalFamilyMaterials.OIL_SHALE.hasTag(MaterialTags.ORE_PROCESSING));
        assertTrue(CoalFamilyMaterials.OIL_SHALE.hasTag(MaterialTags.ORE_FORMS));
        // MT.Asphalt (dust factory, FURNACE/MORTAR varargs): furnace-smeltable dust
        // without ingot forms — excluded from the furnace-mirror candidate intersection.
        assertTrue(CoalFamilyMaterials.ASPHALT.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertFalse(CoalFamilyMaterials.ASPHALT.hasTag(MaterialTags.INGOT_FORMS));
        assertThrows(IllegalArgumentException.class, () -> new MaterialFormVariant(
            CoalFamilyMaterials.ASPHALT, StarterMaterialForms.INGOT));
        assertThrows(IllegalArgumentException.class, () -> new MaterialFormVariant(
            CoalFamilyMaterials.COAL_COKE, StarterMaterialForms.ORE));
    }
}
