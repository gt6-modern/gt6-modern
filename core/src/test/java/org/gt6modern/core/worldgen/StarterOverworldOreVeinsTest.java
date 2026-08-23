// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class StarterOverworldOreVeinsTest {
    @Test
    void starterCatalogKeepsReviewedLegacyStructureAndModernHeightCharacters() {
        List<OreVeinDefinition> definitions = StarterOverworldOreVeins.catalog()
            .definitions();

        assertEquals(
            List.of(
                OreVeinId.gt6Modern("starter/bauxite"),
                OreVeinId.gt6Modern("starter/coal"),
                OreVeinId.gt6Modern("starter/copper"),
                OreVeinId.gt6Modern("starter/gold"),
                OreVeinId.gt6Modern("starter/iron"),
                OreVeinId.gt6Modern("starter/lignite"),
                OreVeinId.gt6Modern("starter/tin")
            ),
            definitions.stream().map(OreVeinDefinition::id).toList()
        );
        assertDefinition(definitions.get(2), -48, -16, 80, 4, 24, StarterMaterials.COPPER_ID);
        assertDefinition(definitions.get(3), -40, -8, 5, 3, 16, StarterMaterials.GOLD_ID);
        assertDefinition(definitions.get(4), -32, 16, 120, 4, 24, StarterMaterials.IRON_ID);
        assertDefinition(definitions.get(6), -8, 64, 170, 5, 24, StarterMaterials.TIN_ID);
        // T127G W-A1 slice (D088): legacy Loader_Worldgen.java L886/L887/L890 —
        // weight/density/size verbatim, heights are per-vein 1.21.1 remaps
        // (distinct role sets are locked by wa1VeinsKeepTheLegacyFourRoleMaterialAssignment).
        assertWa1Vein(
            definition(definitions, "starter/lignite"),
            0, 96, 160, 8, 32,
            Set.of(CoalFamilyMaterials.LIGNITE_ID, CoalFamilyMaterials.COAL_ID)
        );
        assertWa1Vein(
            definition(definitions, "starter/coal"),
            0, 48, 80, 6, 32,
            Set.of(CoalFamilyMaterials.COAL_ID, CoalFamilyMaterials.LIGNITE_ID)
        );
        assertWa1Vein(
            definition(definitions, "starter/bauxite"),
            0, 64, 80, 4, 24,
            Set.of(ChemistryMaterials.BAUXITE_ID, ChemistryMaterials.ILMENITE_ID)
        );
        assertEquals(3, StarterOverworldOreVeins.GRID_SPACING_CHUNKS);
        assertTrue(StarterOverworldOreVeins.catalog().isBiomeAgnostic());
    }

    @Test
    void wa1VeinsKeepTheLegacyFourRoleMaterialAssignment() {
        List<OreVeinDefinition> definitions = StarterOverworldOreVeins.catalog()
            .definitions();

        // L886: Lignite x3 + Coal spread.
        OreVeinDefinition lignite = definition(definitions, "starter/lignite");
        assertEquals(
            OreVeinMaterials.of(
                CoalFamilyMaterials.LIGNITE_ID,
                CoalFamilyMaterials.LIGNITE_ID,
                CoalFamilyMaterials.LIGNITE_ID,
                CoalFamilyMaterials.COAL_ID
            ),
            lignite.materials()
        );
        // L887: Coal x3 + Lignite spread.
        OreVeinDefinition coal = definition(definitions, "starter/coal");
        assertEquals(
            OreVeinMaterials.of(
                CoalFamilyMaterials.COAL_ID,
                CoalFamilyMaterials.COAL_ID,
                CoalFamilyMaterials.COAL_ID,
                CoalFamilyMaterials.LIGNITE_ID
            ),
            coal.materials()
        );
        // L890: OREMATS.Bauxite x3 + OREMATS.Ilmenite spread.
        OreVeinDefinition bauxite = definition(definitions, "starter/bauxite");
        assertEquals(
            OreVeinMaterials.of(
                ChemistryMaterials.BAUXITE_ID,
                ChemistryMaterials.BAUXITE_ID,
                ChemistryMaterials.BAUXITE_ID,
                ChemistryMaterials.ILMENITE_ID
            ),
            bauxite.materials()
        );
    }

    @Test
    void starterCatalogMatchesOnlyTheOverworld() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        WorldgenLocation nether = location("minecraft:the_nether");

        assertEquals(7, catalog.defaultEnabled(overworld).size());
        assertTrue(catalog.defaultEnabled(nether).isEmpty());
    }

    @Test
    void fixedAuditSeedSelectsEveryStarterResourceAcrossTheDeterministicMap() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        Set<OreVeinId> selected = new HashSet<>();
        for (int regionX = -16; regionX < 16; regionX++) {
            for (int regionZ = -16; regionZ < 16; regionZ++) {
                OreVeinPlacementPlanner.plan(
                    602_214_076_000L,
                    NamespacedId.parse("minecraft:overworld"),
                    StarterOverworldOreVeins.CATALOG_ID,
                    new OreVeinRegion(regionX, regionZ),
                    catalog,
                    overworld,
                    StarterOverworldOreVeins.GRID_SPACING_CHUNKS,
                    0,
                    0
                ).ifPresent(placement -> selected.add(placement.definition().id()));
            }
        }

        assertEquals(
            Set.of(
                OreVeinId.gt6Modern("starter/bauxite"),
                OreVeinId.gt6Modern("starter/coal"),
                OreVeinId.gt6Modern("starter/copper"),
                OreVeinId.gt6Modern("starter/gold"),
                OreVeinId.gt6Modern("starter/iron"),
                OreVeinId.gt6Modern("starter/lignite"),
                OreVeinId.gt6Modern("starter/tin")
            ),
            selected
        );
    }

    private static OreVeinDefinition definition(
        List<OreVeinDefinition> definitions,
        String path
    ) {
        OreVeinId id = OreVeinId.gt6Modern(path);
        return definitions.stream()
            .filter(definition -> definition.id().equals(id))
            .findFirst()
            .orElseThrow();
    }

    private static void assertDefinition(
        OreVeinDefinition definition,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        org.gt6modern.core.material.MaterialId material
    ) {
        assertEquals(
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            definition.heightRange()
        );
        assertEquals(weight, definition.selectionWeight());
        assertEquals(density, definition.density());
        assertEquals(size, definition.horizontalSizeBlocks());
        assertEquals(16, definition.minimumDistanceFromSpawnBlocks());
        assertFalse(definition.indicatorRocks());
        assertEquals(Set.of(material), definition.materials().distinctMaterials());
    }

    private static void assertWa1Vein(
        OreVeinDefinition definition,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        Set<org.gt6modern.core.material.MaterialId> distinctMaterials
    ) {
        assertEquals(
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            definition.heightRange()
        );
        assertEquals(weight, definition.selectionWeight());
        assertEquals(density, definition.density());
        assertEquals(size, definition.horizontalSizeBlocks());
        assertEquals(16, definition.minimumDistanceFromSpawnBlocks());
        assertFalse(definition.indicatorRocks());
        assertEquals(distinctMaterials, definition.materials().distinctMaterials());
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            Set.of(),
            NamespacedId.parse("minecraft:plains"),
            Set.of()
        );
    }
}
