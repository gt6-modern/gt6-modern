// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * P12-F03: locks the salt-family catalog to the pinned legacy MT.java entries
 * (gregapi/data/MT.java @ 3703e403) - thermal heat() pairs (single-argument
 * heat = boiling 2x melting), the dust/dustdcmp/dustelec/oredustdcmp factory
 * tag chains (G_DUST + MORTAR, DECOMPOSABLE), and the deliberate dust-only
 * form capability of the reviewed registration plan.
 *
 * <p>All 10 materials including Na/K/Si elements are verified here.
 */
class SaltFamilyMaterialsTest {
    @Test
    void allTenSaltMaterialsAreRegisteredWithDustForms() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        assertEquals(10, SaltFamilyMaterials.values().size());
        for (Material material : SaltFamilyMaterials.values()) {
            assertEquals(material, registry.get(material.id()).orElseThrow());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS),
                () -> "salt material must carry DUST_FORMS: " + material.id());
        }
    }

    @Test
    void elementalSaltPropertiesMatchThePinnedMtJavaEntries() {
        assertElement(SaltFamilyMaterials.SODIUM, "Na", 11, 11, 370, 1156,
            new RgbaColor(0, 0, 150, 255));
        assertElement(SaltFamilyMaterials.POTASSIUM, "K", 19, 20, 336, 1032,
            new RgbaColor(250, 250, 250, 255));
        assertElement(SaltFamilyMaterials.SILICON, "Si", 14, 14, 1687, 3538,
            new RgbaColor(60, 60, 80, 255));
    }

    @Test
    void thermalPairsMatchThePinnedHeatCalls() {
        // MT.java L1090 MnO2 .heat( 808, 2334).
        assertEquals(new ThermalProperties(808, 2334),
            SaltFamilyMaterials.MANGANESE_DIOXIDE.thermalProperties());
        // MT.java L1126 LiOH .heat( 735, 1197).
        assertEquals(new ThermalProperties(735, 1197),
            SaltFamilyMaterials.LITHIUM_HYDROXIDE.thermalProperties());
        // MT.java L1100 MgCl2 .heat( 987, 1685).
        assertEquals(new ThermalProperties(987, 1685),
            SaltFamilyMaterials.MAGNESIUM_CHLORIDE.thermalProperties());
        // MT.java L3763 Bischofite: no heat() call -> legacy defaults 1000/3000.
        assertEquals(new ThermalProperties(1000, 3000),
            SaltFamilyMaterials.BISCHOFITE.thermalProperties());
        // MT.java L1105 CaSO4 .heat(1730, 3000).
        assertEquals(new ThermalProperties(1730, 3000),
            SaltFamilyMaterials.CALCIUM_SULFATE.thermalProperties());
        // MT.java L1137 Na2SO4 .heat(1157, 1702).
        assertEquals(new ThermalProperties(1157, 1702),
            SaltFamilyMaterials.SODIUM_SULFATE.thermalProperties());
        // MT.java L1139 Na2CO3 .heat(1124): single-argument heat, boiling = 2x.
        assertEquals(new ThermalProperties(1124, 2248),
            SaltFamilyMaterials.SODIUM_CARBONATE.thermalProperties());
    }

    @Test
    void mortarGrindabilityFollowsTheLegacyMortarFlags() {
        // dust()/dustdcmp()/dustelec() chains and the explicit MORTAR entries
        // are grindable; alkali metals, metalloid silicon and the MgCl2
        // oredustdcmp chain have no MORTAR.
        for (Material material : SaltFamilyMaterials.values()) {
            boolean expected = switch (material.id().value().path()) {
                case "manganese_dioxide", "lithium_hydroxide", "bischofite",
                    "calcium_sulfate", "sodium_sulfate", "sodium_carbonate" -> true;
                default -> false;
            };
            assertEquals(expected, material.hasTag(MaterialTags.MORTAR_GRINDABLE),
                () -> "MORTAR_GRINDABLE mismatch: " + material.id());
        }
        // The dcmp family is DECOMPOSABLE; the elements are not.
        assertTrue(SaltFamilyMaterials.MANGANESE_DIOXIDE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.LITHIUM_HYDROXIDE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.MAGNESIUM_CHLORIDE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.BISCHOFITE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.CALCIUM_SULFATE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.SODIUM_SULFATE.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(SaltFamilyMaterials.SODIUM_CARBONATE.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(SaltFamilyMaterials.SODIUM.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(SaltFamilyMaterials.POTASSIUM.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(SaltFamilyMaterials.SILICON.hasTag(MaterialTags.DECOMPOSABLE));
    }

    @Test
    void formCapabilityStaysDustOnlyPerTheReviewedPlan() {
        for (Material material : SaltFamilyMaterials.values()) {
            assertFalse(material.hasTag(MaterialTags.INGOT_FORMS),
                () -> "legacy INGOTS stay out of the dust-only plan: " + material.id());
            assertFalse(material.hasTag(MaterialTags.ORE_FORMS),
                () -> "salt materials never place world ores: " + material.id());
        }
    }

    private static void assertElement(
        Material material,
        String symbol,
        int protons,
        int neutrons,
        long meltingPoint,
        long boilingPoint,
        RgbaColor color
    ) {
        assertEquals(MaterialKind.ELEMENT, material.kind());
        assertEquals(new ElementStats(symbol, protons, neutrons), material.elementStats().orElseThrow());
        assertEquals(new ThermalProperties(meltingPoint, boilingPoint), material.thermalProperties());
        assertEquals(color, material.solidColor());
    }
}
