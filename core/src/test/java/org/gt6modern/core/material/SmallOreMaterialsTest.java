// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * T127G task 6 (D092) + task 11 (D098) + W-I1 (D099): the 9 small-ore
 * primaries (task 11 adds nikolite; W-I1 adds Efrine) locked to the T120 material catalog
 * catalog (migration/generated/material-catalog.json by legacySymbol; MT.java
 * lines cited per entry in SmallOreMaterials).
 */
class SmallOreMaterialsTest {
    @Test
    void catalogIsCompleteAndOrdered() {
        assertEquals(
            List.of(
                "amber", "craponite", "eudialyte", "malachite", "pollucite",
                "pyrite", "sulfur", "nikolite", "efrine"
            ),
            SmallOreMaterials.values().stream()
                .map(material -> material.id().value().path())
                .toList()
        );
        for (Material material : SmallOreMaterials.values()) {
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS), material.id().toString());
            assertEquals(
                material.equals(SmallOreMaterials.MALACHITE),
                material.hasTag(MaterialTags.ORE_PROCESSING),
                material.id().toString()
            );
        }
    }

    @Test
    void efrineIsTheT120MetaloreIdentity() {
        // MT.java L1835: metalore 8747, RGBA 80/107/72/255,
        // heat(MeteoricSteel). MT.java L1738 derives Meteoric Steel from
        // Steel 2046/3134 K + 200 K on each boundary.
        assertMaterial(
            SmallOreMaterials.EFRINE,
            "efrine",
            2246,
            3334,
            new RgbaColor(80, 107, 72, 255),
            List.of()
        );
        assertEquals(MaterialKind.SIMPLE, SmallOreMaterials.EFRINE.kind());
        assertTrue(SmallOreMaterials.EFRINE.hasTag(MaterialTags.MAGNETIC_PASSIVE));
        assertFalse(SmallOreMaterials.EFRINE.hasTag(MaterialTags.INGOT_FORMS));
    }

    @Test
    void gemEntriesAreVerbatim() {
        // MT.java L1439: valgem Amber, SET_RUBY 255,180,0,127; heat(473) ->
        // boiling 946; MORTAR flag.
        assertMaterial(SmallOreMaterials.AMBER, "amber", 473, 946,
            new RgbaColor(255, 180, 0, 127), List.of());
        assertTrue(SmallOreMaterials.AMBER.hasTag(MaterialTags.MORTAR_GRINDABLE));
        // MT.java L1442: valgem Craponite, SET_FLINT 255,170,185,127; no
        // heat() -> defaults; MORTAR flag.
        assertMaterial(SmallOreMaterials.CRAPONITE, "craponite", 1000, 3000,
            new RgbaColor(255, 170, 185, 127), List.of());
        assertTrue(SmallOreMaterials.CRAPONITE.hasTag(MaterialTags.MORTAR_GRINDABLE));
    }

    @Test
    void mineralEntriesAreVerbatim() {
        // MT.java L1513: Eudialyte setMcfg Zircon18/MnO3 3/Na15/Ca6/Cl2/
        // SiO2 75/O12; SET_LAPIS 155,96,114.
        assertMaterial(SmallOreMaterials.EUDIALYTE, "eudialyte", 1000, 3000,
            new RgbaColor(155, 96, 114, 255),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("zircon"), 18),
                new MaterialComponent(MaterialId.gt6Modern("pyrolusite"), 3),
                new MaterialComponent(MaterialId.gt6Modern("sodium"), 15),
                new MaterialComponent(MaterialId.gt6Modern("calcium"), 6),
                new MaterialComponent(MaterialId.gt6Modern("chlorine"), 2),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 75),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 12)
            ));
        // MT.java L3755: Malachite setMcfg Cu2/CO3 4/H2/O2 (CO3 via the T120
        // mechanical mapping carbon_trioxide, D089 precedent).
        assertMaterial(SmallOreMaterials.MALACHITE, "malachite", 1000, 3000,
            new RgbaColor(5, 95, 5, 255),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("copper"), 2),
                new MaterialComponent(MaterialId.gt6Modern("carbon_trioxide"), 4),
                new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 2),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
            ));
        // MT.java L3738: Pollucite setMcfg Al2O3 5/Cs2/SiO2 12/H2O 6/O1.
        assertMaterial(SmallOreMaterials.POLLUCITE, "pollucite", 1000, 3000,
            new RgbaColor(240, 210, 210, 255),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
                new MaterialComponent(MaterialId.gt6Modern("caesium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
                new MaterialComponent(MaterialId.gt6Modern("water"), 6),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
            ));
    }

    @Test
    void pyriteAndSulfurAreVerbatim() {
        // MT.java L1237: Pyrite uumMcfg Fe1/S2; SET_SHINY 255,230,80;
        // MORTAR + MAGNETIC_PASSIVE flags.
        assertMaterial(SmallOreMaterials.PYRITE, "pyrite", 1000, 3000,
            new RgbaColor(255, 230, 80, 255),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
                new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
            ));
        assertTrue(SmallOreMaterials.PYRITE.hasTag(MaterialTags.MAGNETIC_PASSIVE));
        // MT.java L404: polyatomic Sulfur S 16/16, 388/717, SET_FINE
        // 234,234,0; MORTAR flag.
        assertMaterial(SmallOreMaterials.SULFUR, "sulfur", 388, 717,
            new RgbaColor(234, 234, 0, 255),
            List.of());
        assertEquals(
            new ElementStats("S", 16, 16),
            SmallOreMaterials.SULFUR.elementStats().orElseThrow()
        );
        assertTrue(SmallOreMaterials.SULFUR.hasTag(MaterialTags.MORTAR_GRINDABLE));
    }

    private static void assertMaterial(
        Material material,
        String path,
        long melting,
        long boiling,
        RgbaColor color,
        List<MaterialComponent> components
    ) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(new ThermalProperties(melting, boiling), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(components, material.components());
    }
}
