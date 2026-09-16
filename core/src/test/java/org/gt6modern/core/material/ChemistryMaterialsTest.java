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
 * T127F batch D2: the chemistry/ore material catalog extension is locked to the T120
 * material catalog (legacySymbol identities, mcfg/uumMcfg compositions, RGBA factory
 * arguments, legacy heat() semantics incl. single-argument boiling = 2x and the 1000/3000
 * defaults for materials without a heat() call).
 */
class ChemistryMaterialsTest {
    @Test
    void allElevenExtensionMaterialsAreRegistered() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (Material material : ChemistryMaterials.values()) {
            assertEquals(material, registry.get(material.id()).orElseThrow());
        }
        // 5 starters + 20 bulk + 11 chemistry + 5 ore-washing reagents
        // + 6 coal-family + 71 T127G task 4
        // vein-role materials (D089) + 12 task 5 bedrock-ore primaries (D091)
        // + 7 task 6 small-ore primaries (D092) + 8 task 7 stone-layer
        // rocks (D093) + 8 task 8 stone-layer ore primaries (D094)
        // + 5 task 9 inline-site primaries (D096)
        // + 1 task 11 small-ore primary nikolite (D098)
        // + 1 W-I1 Nether small-ore primary Efrine (D099)
        // + 3 random-gem primaries Jade/Onyx Red/Onyx Black
        // + 5 W-I2 Nether bedrock-ore primaries (D100)
        // + 4 W-END End materials (D122; renumbers the void predeclared D103).
        // + 3 Tiger-Eye-A random-small-gem primaries.
        // + 10 P12-F03 salt-family materials.
        // + 3 P12-F03 calcium/silica prerequisite materials (calcium,
        // silicon_dioxide, calcium_carbonate).
        assertEquals(258, registry.size());
        // + 3 Aventurine-A RANDOM_SMALL_GEM_ORE materials
        // + 5 W-I2 Nether bedrock-ore primaries (D100)
        // + 4 W-END End materials (D122; renumbers the void predeclared D103).
        // + 4 W-END End materials (D122; renumbers the void predeclared D103)
        // + 3 warm Jasper random-small-gem materials
        // + 3 tiger-eye batch B random-small-gem primaries.
    }

    @Test
    void bauxiteCompositionAndThermalAreLockedToT120() {
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("rutile"), 1),
                new MaterialComponent(MaterialId.gt6Modern("ilmenite"), 2),
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 2)
            ),
            ChemistryMaterials.BAUXITE.components()
        );
        assertEquals(2800, ChemistryMaterials.BAUXITE.thermalProperties().meltingPointKelvin());
        // Legacy single-argument heat(2800): boiling = 2 * melting (OreDictMaterial.java L912).
        assertEquals(5600, ChemistryMaterials.BAUXITE.thermalProperties().boilingPointKelvin());
        assertEquals(new RgbaColor(200, 100, 0, 255), ChemistryMaterials.BAUXITE.solidColor());
    }

    @Test
    void ilmeniteKeepsLegacyDefaultThermalAndCarriesTheT120Composition() {
        // No heat() call on MT.OREMATS.Ilmenite -> legacy defaults 1000/3000 (L248).
        assertEquals(1000, ChemistryMaterials.ILMENITE.thermalProperties().meltingPointKelvin());
        assertEquals(3000, ChemistryMaterials.ILMENITE.thermalProperties().boilingPointKelvin());
        assertEquals(3, ChemistryMaterials.ILMENITE.components().size());
        assertEquals(
            MaterialId.gt6Modern("oxygen"),
            ChemistryMaterials.ILMENITE.components().get(2).materialId()
        );
        assertEquals(3, ChemistryMaterials.ILMENITE.components().get(2).parts());
    }

    @Test
    void rutileThermalFollowsTheTitaniumAnchoredLegacyExpression() {
        // MT.TiO2 heat(Ti.mMeltingPoint + 100, Ti.mBoilingPoint); titanium is 1941/3560 in the
        // reviewed core catalog.
        assertEquals(2041, ChemistryMaterials.RUTILE.thermalProperties().meltingPointKelvin());
        assertEquals(3560, ChemistryMaterials.RUTILE.thermalProperties().boilingPointKelvin());
    }

    @Test
    void hydroxidesAndAluminatesCarryExactT120HeatPairs() {
        assertEquals(633, ChemistryMaterials.POTASSIUM_HYDROXIDE.thermalProperties().meltingPointKelvin());
        assertEquals(1600, ChemistryMaterials.POTASSIUM_HYDROXIDE.thermalProperties().boilingPointKelvin());
        assertEquals(596, ChemistryMaterials.SODIUM_HYDROXIDE.thermalProperties().meltingPointKelvin());
        assertEquals(1661, ChemistryMaterials.SODIUM_HYDROXIDE.thermalProperties().boilingPointKelvin());
        assertEquals(1920, ChemistryMaterials.POTASSIUM_ALUMINATE.thermalProperties().meltingPointKelvin());
        assertEquals(3840, ChemistryMaterials.POTASSIUM_ALUMINATE.thermalProperties().boilingPointKelvin());
        assertEquals(1920, ChemistryMaterials.SODIUM_ALUMINATE.thermalProperties().meltingPointKelvin());
        assertEquals(3840, ChemistryMaterials.SODIUM_ALUMINATE.thermalProperties().boilingPointKelvin());
    }

    @Test
    void oreByproductExtensionsMatchThePinnedDefinitions() {
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
                new MaterialComponent(MaterialId.gt6Modern("clay"), 18)
            ),
            ChemistryMaterials.KAOLINITE.components()
        );
        assertEquals(new ThermalProperties(2000, 4000),
            ChemistryMaterials.KAOLINITE.thermalProperties());
        assertEquals(
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("aluminium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
            ),
            ChemistryMaterials.ALUMINA.components()
        );
        assertEquals(new ThermalProperties(2345, 3250),
            ChemistryMaterials.ALUMINA.thermalProperties());
        assertEquals(MaterialKind.ELEMENT, ChemistryMaterials.ARSENIC.kind());
        assertEquals(new ElementStats("As", 33, 42),
            ChemistryMaterials.ARSENIC.elementStats().orElseThrow());
        assertEquals(new ThermalProperties(887, 1090),
            ChemistryMaterials.ARSENIC.thermalProperties());
        assertEquals(new ThermalProperties(573, 1146),
            ChemistryMaterials.ALUMINIUM_HYDROXIDE.thermalProperties());
        for (Material material : List.of(
            ChemistryMaterials.KAOLINITE,
            ChemistryMaterials.ALUMINA,
            ChemistryMaterials.ARSENIC,
            ChemistryMaterials.ALUMINIUM_HYDROXIDE
        )) {
            new MaterialFormVariant(material, StarterMaterialForms.CRUSHED_PURIFIED_TINY);
            new MaterialFormVariant(material, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY);
        }
    }

    @Test
    void oreMaterialsSupportCrushedFormsWhilePureChemicalsStayDustOnly() {
        new MaterialFormVariant(
            ChemistryMaterials.ILMENITE, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY);
        new MaterialFormVariant(
            ChemistryMaterials.RUTILE, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY);
        new MaterialFormVariant(ChemistryMaterials.BAUXITE, StarterMaterialForms.DUST);
        new MaterialFormVariant(ChemistryMaterials.POTASSIUM_HYDROXIDE, StarterMaterialForms.SMALL_DUST);
        new MaterialFormVariant(ChemistryMaterials.SODIUM_HYDROXIDE, StarterMaterialForms.TINY_DUST);
        assertThrows(IllegalArgumentException.class, () -> new MaterialFormVariant(
            ChemistryMaterials.POTASSIUM_HYDROXIDE, StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY));
        // T127G W-A1 (D088): Bauxite and Ilmenite carry ORE_FORMS because the legacy
        // ore.large.bauxite vein places them as real blocks. T127G task 4 (D089)
        // extends the same to Rutile (ore.large.titanium top/bottom roles); the pure
        // chemicals stay processed-ore-only without world ore blocks.
        assertTrue(ChemistryMaterials.BAUXITE.hasTag(MaterialTags.ORE_PROCESSING));
        assertTrue(ChemistryMaterials.BAUXITE.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(ChemistryMaterials.ILMENITE.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(ChemistryMaterials.RUTILE.hasTag(MaterialTags.ORE_FORMS));
        assertFalse(ChemistryMaterials.POTASSIUM_ALUMINATE.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(ChemistryMaterials.POTASSIUM_ALUMINATE.hasTag(MaterialTags.DUST_FORMS));
    }
}
