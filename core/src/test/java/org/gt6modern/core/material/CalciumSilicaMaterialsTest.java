// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * P12-F03: locks the prerequisite calcium/silica chemistry catalog to the
 * pinned legacy MT.java entries (gregapi/data/MT.java @ 3703e403) - the
 * {@code alkaline} element factory (metal + MOLTEN), the {@code oredustdcmp}
 * factory chain (dust forms + DECOMPOSABLE, MORTAR only with the explicit
 * flag), and the deliberate dust-only form capability of the reviewed
 * registration plan.
 */
class CalciumSilicaMaterialsTest {
    @Test
    void allPrerequisiteMaterialsAreRegisteredWithDustForms() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (Material material : CalciumSilicaMaterials.values()) {
            assertEquals(material, registry.get(material.id()).orElseThrow());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS),
                () -> "prerequisite material must carry DUST_FORMS: " + material.id());
        }
    }

    @Test
    void calciumMatchesThePinnedAlkalineEntry() {
        // MT.java L408: Ca = alkaline( 200, "Calcium", "Ca", 20, 20, 1115,
        // 1757, 1.54, SET_METALLIC, 255, 245, 245, UUM, FUSION); alkaline
        // puts METAL + MOLTEN.
        Material calcium = CalciumSilicaMaterials.CALCIUM;
        assertEquals(MaterialKind.ELEMENT, calcium.kind());
        assertEquals(new ElementStats("Ca", 20, 20), calcium.elementStats().orElseThrow());
        assertEquals(new ThermalProperties(1115, 1757), calcium.thermalProperties());
        assertEquals(new RgbaColor(255, 245, 245, 255), calcium.solidColor());
        assertTrue(calcium.hasTag(MaterialTags.METAL));
        assertTrue(calcium.hasTag(MaterialTags.MOLTEN));
        assertFalse(calcium.hasTag(MaterialTags.DECOMPOSABLE));
    }

    @Test
    void siliconDioxideMatchesThePinnedOreDustDcmpEntry() {
        // MT.java L1056: SiO2 = oredustdcmp( 8000, "Silicon Dioxide",
        // SET_QUARTZ, 200, 200, 200, 255, BRITTLE, QUARTZ, CRYSTALLISABLE,
        // FURNACE, UNRECYCLABLE).heat(1986, 3220).
        Material sio2 = CalciumSilicaMaterials.SILICON_DIOXIDE;
        assertEquals(MaterialKind.SIMPLE, sio2.kind());
        assertEquals(new ThermalProperties(1986, 3220), sio2.thermalProperties());
        assertEquals(new RgbaColor(200, 200, 200, 255), sio2.solidColor());
        assertTrue(sio2.hasTag(MaterialTags.DUST_FORMS));
        assertTrue(sio2.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(sio2.hasTag(MaterialTags.MORTAR_GRINDABLE));
        assertFalse(sio2.hasTag(MaterialTags.MOLTEN));
    }

    @Test
    void calciumCarbonateMatchesThePinnedOreDustDcmpEntry() {
        // MT.java L1108: CaCO3 = oredustdcmp( 9107, "Calcite", SET_DULL,
        // 250, 230, 220, 255, MELTING, MOLTEN, INGOTS, MORTAR, ...).
        // heat(1612, 3000); explicit MORTAR + MELTING/MOLTEN.
        Material caco3 = CalciumSilicaMaterials.CALCIUM_CARBONATE;
        assertEquals(MaterialKind.SIMPLE, caco3.kind());
        assertEquals(new ThermalProperties(1612, 3000), caco3.thermalProperties());
        assertEquals(new RgbaColor(250, 230, 220, 255), caco3.solidColor());
        assertTrue(caco3.hasTag(MaterialTags.DUST_FORMS));
        assertTrue(caco3.hasTag(MaterialTags.DECOMPOSABLE));
        assertTrue(caco3.hasTag(MaterialTags.MORTAR_GRINDABLE));
        assertTrue(caco3.hasTag(MaterialTags.MOLTEN));
    }

    @Test
    void formCapabilityStaysDustOnlyPerTheReviewedPlan() {
        for (Material material : CalciumSilicaMaterials.values()) {
            assertFalse(material.hasTag(MaterialTags.INGOT_FORMS),
                () -> "legacy INGOTS stay out of the dust-only plan: " + material.id());
            assertFalse(material.hasTag(MaterialTags.ORE_FORMS),
                () -> "prerequisite materials never place world ores: " + material.id());
        }
    }
}
