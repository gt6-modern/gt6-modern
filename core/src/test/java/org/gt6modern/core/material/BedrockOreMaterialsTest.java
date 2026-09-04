// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127G task 5 (D091): the 12 bedrock-ore primaries locked to the T120
 * material catalog (migration/generated/material-catalog.json by legacySymbol;
 * MT.java lines cited per entry in BedrockOreMaterials).
 */
class BedrockOreMaterialsTest {
    @Test
    void catalogIsCompleteAndOrdered() {
        List<String> ids = BedrockOreMaterials.values().stream()
            .map(material -> material.id().value().path())
            .toList();
        assertEquals(List.of(
            "ferberite", "wolframite", "stolzite", "huebnerite", "arsenopyrite",
            "vanadium_pentoxide", "hematite", "sphalerite", "smithsonite", "niter",
            "cassiterite", "chalcopyrite"
        ), ids);
        Set<String> oreProcessing = Set.of(
            "wolframite", "huebnerite", "arsenopyrite", "hematite"
        );
        for (Material material : BedrockOreMaterials.values()) {
            assertTrue(material.hasTag(MaterialTags.ORE_FORMS), material.id().toString());
            assertTrue(material.hasTag(MaterialTags.DUST_FORMS), material.id().toString());
            assertEquals(
                oreProcessing.contains(material.id().value().path()),
                material.hasTag(MaterialTags.ORE_PROCESSING),
                material.id().toString()
            );
        }
    }

    @Test
    void tungstenFamilyCompositionsAndColorsAreVerbatim() {
        // MT.java L3727: Fe 1*U, WO3 4*U, O 1*U; SET_DULL 55,50,35.
        assertMineral(BedrockOreMaterials.FERBERITE, "ferberite", 1000, 3000,
            new RgbaColor(55, 50, 35, 255),
            "iron", 1, "tungsten_trioxide", 4, "oxygen", 1);
        // MT.java L3726: Mg 1*U, WO3 4*U, O 1*U.
        assertMineral(BedrockOreMaterials.WOLFRAMITE, "wolframite", 1000, 3000,
            new RgbaColor(55, 50, 35, 255),
            "magnesium", 1, "tungsten_trioxide", 4, "oxygen", 1);
        // MT.java L3731: Pb 1*U, WO3 4*U, O 1*U.
        assertMineral(BedrockOreMaterials.STOLZITE, "stolzite", 1000, 3000,
            new RgbaColor(55, 50, 35, 255),
            "lead", 1, "tungsten_trioxide", 4, "oxygen", 1);
        // MT.java L3728: Mn 1*U, WO3 4*U, O 1*U.
        assertMineral(BedrockOreMaterials.HUEBNERITE, "huebnerite", 1000, 3000,
            new RgbaColor(55, 50, 35, 255),
            "manganese", 1, "tungsten_trioxide", 4, "oxygen", 1);
    }

    @Test
    void baseMetalMineralsAreVerbatim() {
        // MT.java L3715: Fe/As/S 1:1:1; SET_CUBE_SHINY 250,240,30; MORTAR flag.
        assertMineral(BedrockOreMaterials.ARSENOPYRITE, "arsenopyrite", 1000, 3000,
            new RgbaColor(250, 240, 30, 255),
            "iron", 1, "arsenic", 1, "sulfur", 1);
        assertTrue(BedrockOreMaterials.ARSENOPYRITE.hasTag(MaterialTags.MORTAR_GRINDABLE));
        // MT.java L1094: Fe 2*U, O 3*U; heat(2*1811/3) = 1207, boiling 2414;
        // MORTAR + MAGNETIC_PASSIVE flags.
        assertMineral(BedrockOreMaterials.HEMATITE, "hematite", 1207, 2414,
            new RgbaColor(145, 90, 90, 255),
            "iron", 2, "oxygen", 3);
        assertTrue(BedrockOreMaterials.HEMATITE.hasTag(MaterialTags.MAGNETIC_PASSIVE));
        // MT.java L3711: Zn/S 1:1.
        assertMineral(BedrockOreMaterials.SPHALERITE, "sphalerite", 1000, 3000,
            new RgbaColor(222, 222, 0, 255),
            "zinc", 1, "sulfur", 1);
        // MT.java L3757: Zn/C/O 1:1:3.
        assertMineral(BedrockOreMaterials.SMITHSONITE, "smithsonite", 1000, 3000,
            new RgbaColor(110, 223, 210, 255),
            "zinc", 1, "carbon", 1, "oxygen", 3);
        // MT.java L3714: Cu/Fe/S 1:1:2.
        assertMineral(BedrockOreMaterials.CHALCOPYRITE, "chalcopyrite", 1000, 3000,
            new RgbaColor(160, 120, 40, 255),
            "copper", 1, "iron", 1, "sulfur", 2);
    }

    @Test
    void specialEntriesAreVerbatim() {
        // MT.java L1065: V 2*U, O 5*U; MAGNETIC_PASSIVE flag.
        assertMineral(BedrockOreMaterials.VANADIUM_PENTOXIDE, "vanadium_pentoxide",
            1000, 3000, new RgbaColor(50, 50, 50, 255),
            "vanadium", 2, "oxygen", 5);
        assertTrue(
            BedrockOreMaterials.VANADIUM_PENTOXIDE.hasTag(MaterialTags.MAGNETIC_PASSIVE)
        );
        // MT.java L1293: KNO3/NaNO3 1:1; heat(607) -> boiling 1214.
        assertMineral(BedrockOreMaterials.NITER, "niter", 607, 1214,
            new RgbaColor(255, 200, 200, 255),
            "potassium_nitrate", 1, "sodium_nitrate", 1);
        // MT.java L3701: Sn/O 1:2; heat(3*505/2) = 757 (integer division),
        // boiling 1514.
        assertMineral(BedrockOreMaterials.CASSITERITE, "cassiterite", 757, 1514,
            new RgbaColor(220, 220, 220, 255),
            "tin", 1, "oxygen", 2);
    }

    private static void assertMineral(
        Material material,
        String path,
        long melting,
        long boiling,
        RgbaColor color,
        Object... componentPairs
    ) {
        assertEquals(MaterialId.gt6Modern(path), material.id());
        assertEquals(new ThermalProperties(melting, boiling), material.thermalProperties());
        assertEquals(color, material.solidColor());
        assertEquals(expectedComponents(componentPairs), material.components());
    }

    private static List<MaterialComponent> expectedComponents(Object... componentPairs) {
        java.util.ArrayList<MaterialComponent> components = new java.util.ArrayList<>();
        for (int index = 0; index < componentPairs.length; index += 2) {
            components.add(new MaterialComponent(
                MaterialId.gt6Modern((String) componentPairs[index]),
                (Integer) componentPairs[index + 1]
            ));
        }
        return List.copyOf(components);
    }
}
