// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class StarterOverworldOreVeinsTest {
    @Test
    void starterCatalogKeepsReviewedLegacyStructureAndModernHeightCharacters() {
        List<OreVeinDefinition> definitions = StarterOverworldOreVeins.catalog()
            .definitions();

        // 7 pre-task-4 definitions (T103 metals + T127G W-A1) followed by the
        // 24 task 4 W-A2/W-A3 balance (D089); the catalog orders by id.
        assertEquals(
            List.of(
                "apatite", "asbestos", "bauxite", "beryllium", "beryllium2", "coal",
                "copper", "diamond", "galena", "garnet", "gold", "iodinesalt", "iron",
                "lapis", "lignite", "manganese", "molybdenum", "monazite", "nickel",
                "peridot", "pitchblende", "platinum", "quartz", "redstone", "rocksalt",
                "sapphire", "sapphire2", "tetrahedrite", "tin", "titanium", "tungstate"
            ),
            definitions.stream()
                .map(definition -> definition.id().value().path()
                    .substring("starter/".length()))
                .toList()
        );
        // T103 metal surrogates keep their reviewed bands.
        assertDefinition(definition(definitions, "copper"), -48, -16, 80, 4, 24, "copper");
        assertDefinition(definition(definitions, "gold"), -40, -8, 5, 3, 16, "gold");
        assertDefinition(definition(definitions, "iron"), -32, 16, 120, 4, 24, "iron");
        assertDefinition(definition(definitions, "tin"), -8, 64, 170, 5, 24, "tin");
        // T127G W-A1 slice (D088): Loader_Worldgen.java L886/L887/L890.
        assertVein(definition(definitions, "lignite"), 0, 96, 160, 8, 32,
            "lignite", "lignite", "lignite", "coal");
        assertVein(definition(definitions, "coal"), 0, 48, 80, 6, 32,
            "coal", "coal", "coal", "lignite");
        assertVein(definition(definitions, "bauxite"), 0, 64, 80, 4, 24,
            "bauxite", "bauxite", "bauxite", "ilmenite");
        // T127G task 4 W-A2/W-A3 balance (D089): Loader_Worldgen.java
        // L888-L916, weight/density/size verbatim, heights per the D089 remap.
        assertVein(definition(definitions, "apatite"), -8, 24, 60, 3, 16,
            "apatite", "apatite", "blue_phosphorus", "phosphate");
        assertVein(definition(definitions, "lapis"), -40, 8, 40, 5, 16,
            "lazurite", "sodalite", "lapis", "azurite");
        assertVein(definition(definitions, "iodinesalt"), 0, 16, 30, 3, 24,
            "iodine_salt", "salt", "borax", "zeolite");
        assertVein(definition(definitions, "rocksalt"), 0, 16, 30, 3, 24,
            "sylvite", "coltan", "lepidolite", "spodumene");
        assertVein(definition(definitions, "asbestos"), -48, 0, 30, 3, 16,
            "chromite", "talc", "gypsum", "asbestos");
        assertVein(definition(definitions, "sapphire"), -48, 0, 30, 3, 16,
            "blue_sapphire", "orange_sapphire", "yellow_sapphire", "ruby");
        assertVein(definition(definitions, "sapphire2"), -48, 0, 30, 3, 16,
            "green_sapphire", "ruby", "blue_sapphire", "purple_sapphire");
        assertVein(definition(definitions, "garnet"), -48, 0, 60, 3, 16,
            "almandine", "pyrope", "andradite", "uvarovite");
        assertVein(definition(definitions, "pitchblende"), -48, 0, 40, 3, 16,
            "pitchblende", "pitchblende", "uraninite", "uraninite");
        assertVein(definition(definitions, "monazite"), -40, -8, 30, 3, 16,
            "bastnasite", "bastnasite", "monazite", "neodymium");
        assertVein(definition(definitions, "diamond"), -60, -36, 40, 2, 16,
            "graphite", "graphite", "diamond", "graphite");
        assertVein(definition(definitions, "galena"), -24, 24, 40, 5, 16,
            "galena", "galena", "silver", "lead");
        assertVein(definition(definitions, "quartz"), -8, 56, 60, 3, 16,
            "milky_quartz", "barite", "certus_quartz", "certus_quartz");
        assertVein(definition(definitions, "peridot"), -48, 0, 60, 3, 16,
            "kyanite", "magnesium_carbonate", "peridot", "glauconite");
        assertVein(definition(definitions, "platinum"), -8, 8, 5, 3, 16,
            "cooperite", "palladium", "sperrylite", "iridium");
        assertVein(definition(definitions, "molybdenum"), -40, 8, 5, 3, 16,
            "wulfenite", "molybdenite", "molybdenum", "powellite");
        assertVein(definition(definitions, "tungstate"), -40, 8, 10, 3, 16,
            "scheelite", "russellite", "tungstate", "pinalite");
        assertVein(definition(definitions, "manganese"), -40, -24, 20, 3, 16,
            "grossular", "spessartine", "pyrolusite", "coltan");
        assertVein(definition(definitions, "beryllium"), -60, -20, 15, 3, 16,
            "aquamarine", "maxixe", "emerald", "thorium");
        assertVein(definition(definitions, "beryllium2"), -60, -20, 15, 3, 16,
            "bixbite", "goshenite", "heliodor", "morganite");
        assertVein(definition(definitions, "titanium"), -48, 0, 40, 3, 16,
            "rutile", "rutile", "zircon", "ilmenite");
        assertVein(definition(definitions, "nickel"), -48, 0, 40, 3, 16,
            "garnierite", "nickel", "cobaltite", "pentlandite");
        assertVein(definition(definitions, "redstone"), -48, 0, 60, 3, 24,
            "redstone", "redstone", "ruby", "cinnabar");
        assertVein(definition(definitions, "tetrahedrite"), 24, 96, 150, 4, 24,
            "tetrahedrite", "tetrahedrite", "copper", "stibnite");
        assertEquals(3, StarterOverworldOreVeins.GRID_SPACING_CHUNKS);
        assertTrue(StarterOverworldOreVeins.catalog().isBiomeAgnostic());
    }

    @Test
    void starterCatalogMatchesOnlyTheOverworld() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        WorldgenLocation nether = location("minecraft:the_nether");

        assertEquals(31, catalog.defaultEnabled(overworld).size());
        assertTrue(catalog.defaultEnabled(nether).isEmpty());
    }

    @Test
    void fixedAuditSeedSelectsEveryStarterResourceAcrossTheDeterministicMap() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        Set<String> selected = new HashSet<>();
        for (int regionX = -24; regionX < 24; regionX++) {
            for (int regionZ = -24; regionZ < 24; regionZ++) {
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
                ).ifPresent(placement ->
                    selected.add(placement.definition().id().value().path()
                        .substring("starter/".length()))
                );
            }
        }

        assertEquals(
            new HashSet<>(List.of(
                "apatite", "asbestos", "bauxite", "beryllium", "beryllium2", "coal",
                "copper", "diamond", "galena", "garnet", "gold", "iodinesalt", "iron",
                "lapis", "lignite", "manganese", "molybdenum", "monazite", "nickel",
                "peridot", "pitchblende", "platinum", "quartz", "redstone", "rocksalt",
                "sapphire", "sapphire2", "tetrahedrite", "tin", "titanium", "tungstate"
            )),
            selected
        );
    }

    private static OreVeinDefinition definition(
        List<OreVeinDefinition> definitions,
        String path
    ) {
        return definitions.stream()
            .filter(candidate ->
                candidate.id().value().path().equals("starter/" + path))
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
        String material
    ) {
        assertVein(
            definition, minimumBaseY, maximumLayerYExclusive, weight, density, size,
            material, material, material, material
        );
    }

    private static void assertVein(
        OreVeinDefinition definition,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        String top,
        String bottom,
        String between,
        String spread
    ) {
        assertEquals(
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            definition.heightRange()
        );
        assertEquals(weight, definition.selectionWeight());
        assertEquals(density, definition.density());
        assertEquals(size, definition.horizontalSizeBlocks());
        assertEquals(16, definition.minimumDistanceFromSpawnBlocks());
        org.junit.jupiter.api.Assertions.assertTrue(definition.indicatorRocks());
        assertEquals(
            OreVeinMaterials.of(
                MaterialId.gt6Modern(top),
                MaterialId.gt6Modern(bottom),
                MaterialId.gt6Modern(between),
                MaterialId.gt6Modern(spread)
            ),
            definition.materials()
        );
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
