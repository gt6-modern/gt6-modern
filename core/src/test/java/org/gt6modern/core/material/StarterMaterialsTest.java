// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.gt6modern.core.material.generated.GeneratedBulkMaterials;
import org.junit.jupiter.api.Test;

class StarterMaterialsTest {
    @Test
    void elementalPropertiesMatchThePinnedGt6Definitions() {
        assertElement(StarterMaterials.IRON, "Fe", 26, 30, 1811, 3134,
            new RgbaColor(200, 200, 200, 255));
        assertElement(StarterMaterials.COPPER, "Cu", 29, 34, 1357, 2835,
            new RgbaColor(255, 130, 90, 255));
        assertElement(StarterMaterials.GOLD, "Au", 79, 117, 1337, 3129,
            new RgbaColor(255, 230, 80, 255));
        assertElement(StarterMaterials.TIN, "Sn", 50, 68, 505, 2875,
            new RgbaColor(220, 220, 220, 255));

        assertTrue(StarterMaterials.IRON.hasTag(MaterialTags.NEVER_FURNACE));
        assertFalse(StarterMaterials.IRON.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertTrue(StarterMaterials.COPPER.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertFalse(StarterMaterials.GOLD.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertTrue(StarterMaterials.GOLD.hasTag(MaterialTags.SOFT));
        assertTrue(StarterMaterials.TIN.hasTag(MaterialTags.SOLDERING_MATERIAL));
    }

    @Test
    void bronzeMatchesThePinnedThreeToOneAlloyDefinition() {
        Material bronze = StarterMaterials.BRONZE;

        assertEquals(MaterialKind.ALLOY, bronze.kind());
        assertEquals(new ThermalProperties(1357, 2835), bronze.thermalProperties());
        assertEquals(new RgbaColor(210, 130, 60, 255), bronze.solidColor());
        assertEquals(
            List.of(
                new MaterialComponent(StarterMaterials.COPPER_ID, 3),
                new MaterialComponent(StarterMaterials.TIN_ID, 1)
            ),
            bronze.components()
        );
        assertTrue(bronze.hasTag(MaterialTags.DECOMPOSABLE));
        assertFalse(bronze.hasTag(MaterialTags.ORE_FORMS));
    }

    @Test
    void starterRegistryIsCompleteAndDeterministic() {
        MaterialRegistry registry = StarterMaterials.createRegistry();

        // 5 starters + 20 bulk + 11 chemistry + 5 ore-washing reagents
        // + 6 coal-family + 71 task 4 (D089)
        // + 12 task 5 bedrock-ore primaries (D091) + 7 task 6 small-ore
        // primaries (D092) + 8 task 7 stone-layer rocks (D093)
        // + 8 task 8 stone-layer ore primaries (D094)
        // + 5 task 9 inline-site primaries (D096)
        // + 1 task 11 small-ore primary nikolite (D098)
        // + 1 W-I1 Nether small-ore primary Efrine (D099)
        // + 3 random-gem primaries Jade/Onyx Red/Onyx Black
        // + 5 W-I2 Nether bedrock-ore primaries (D100)
        // + 4 W-END End materials (D122; renumbers the void predeclared D103).
        // + 1 P12-F03 Sluice Sand (MT.SluiceSand 8102).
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
        // + 3 Tiger-Eye-A random-small-gem primaries.
        assertEquals(
            Stream.of(
                Stream.of(StarterMaterials.BRONZE, StarterMaterials.COPPER, StarterMaterials.GOLD, StarterMaterials.IRON, StarterMaterials.TIN),
                GeneratedBulkMaterials.values().stream(),
                ChemistryMaterials.values().stream(),
                OreProcessingReagentMaterials.values().stream(),
                CoalFamilyMaterials.values().stream(),
                LargeVeinMaterials.values().stream(),
                BedrockOreMaterials.values().stream(),
                SmallOreMaterials.values().stream(),
                JasperColorMaterials.values().stream(),
                OnyxJadeMaterials.values().stream(),
                AventurineAMaterials.values().stream(),
                AventurineBMaterials.values().stream(),
                NetherBedrockOreMaterials.values().stream(),
                StoneLayerMaterials.values().stream(),
                StoneLayerOreMaterials.values().stream(),
                WarmJasperMaterials.values().stream(),
                SpinelBalasMaterials.values().stream(),
                TigerEyeAMaterials.values().stream(),
                AmazoniteOpalMaterials.values().stream(),
                TigerEyeBMaterials.values().stream(),
                PotassiumNitrateMaterial.values().stream(),
                FluoriteMaterials.values().stream(),
                EndMaterials.values().stream(),
                CompleteStoneLayerMaterials.values().stream(),
                SluiceSandMaterial.values().stream(),
                SaltFamilyMaterials.values().stream(),
                CalciumSilicaMaterials.values().stream()
            )
                .flatMap(stream -> stream)
                .sorted(java.util.Comparator.comparing(material -> material.id().toString()))
                .toList(),
            registry.values()
        );
        assertEquals(StarterMaterials.IRON, registry.require(StarterMaterials.IRON_ID));
    }

    /**
     * R1 review finding 1 (PR #41): the four End-dimension materials must
     * never carry MORTAR_GRINDABLE. Their legacy registrations (MT.java
     * L744/L696 G_INGOT_MACHINE_ORES, metalore L1824 G_INGOT_ORES,
     * valgemelec L1434 G_GEM_ORES) include no MORTAR flag - the TD.java
     * L601-L610 tag groups do not contain it - so enabling the tag here
     * would silently unlock non-legacy mortar recipe paths.
     */
    @Test
    void endDimensionMaterialsNeverCarryMortarGrindable() {
        for (Material material : EndMaterials.values()) {
            assertFalse(
                material.hasTag(MaterialTags.MORTAR_GRINDABLE),
                () -> "End material must not be mortar-grindable: " + material.id()
            );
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
        assertTrue(material.hasTag(MaterialTags.METAL));
        assertTrue(material.hasTag(MaterialTags.ORE_FORMS));
        assertTrue(material.hasTag(MaterialTags.DUST_FORMS));
        assertTrue(material.hasTag(MaterialTags.INGOT_FORMS));
    }
}
