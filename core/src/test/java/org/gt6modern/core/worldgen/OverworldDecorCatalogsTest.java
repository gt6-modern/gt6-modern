// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the 22 Overworld decoration registrations locked
 * verbatim to Loader_Worldgen.java L576-L581, L603-L615 and L630-L633.
 */
class OverworldDecorCatalogsTest {

    @Test
    void surfaceWatersLockLegacyRegistrationOrder() {
        // L576-L578: ocean before river before swamp (the legacy comments
        // mark the order as a hard contract).
        assertEquals(3, OverworldSurfaceWaters.PASSES.size());
        assertEquals(OverworldSurfaceWaters.Kind.OCEAN, OverworldSurfaceWaters.PASSES.get(0));
        assertEquals(OverworldSurfaceWaters.Kind.RIVER, OverworldSurfaceWaters.PASSES.get(1));
        assertEquals(OverworldSurfaceWaters.Kind.SWAMP, OverworldSurfaceWaters.PASSES.get(2));
        assertEquals(
            "ocean.seawater", OverworldSurfaceWaters.REGISTRATION_NAMES.get(0));
        assertEquals(
            "river.riverwater", OverworldSurfaceWaters.REGISTRATION_NAMES.get(1));
        assertEquals(
            "swamp.dirtywater", OverworldSurfaceWaters.REGISTRATION_NAMES.get(2));
        assertEquals(
            "gt6modern:sea_water", OverworldSurfaceWaters.Kind.OCEAN.blockId().toString());
        assertEquals(
            "gt6modern:riverwater", OverworldSurfaceWaters.Kind.RIVER.blockId().toString());
        assertEquals(
            "gt6modern:water_dirty", OverworldSurfaceWaters.Kind.SWAMP.blockId().toString());
        // The river gate excludes ocean biomes (WorldgenRiver L53).
        assertEquals(DecorBiomeGroup.RIVER, OverworldSurfaceWaters.Kind.RIVER.biomeGroup());
    }

    @Test
    void groundLogsLockLegacyRegistrationOrderAndValues() {
        // L603-L606: dry(1,8), rotten(1,3), mossy(1,8), frozen(1,8).
        var variants = OverworldGroundLogs.VARIANTS;
        assertEquals(4, variants.size());
        assertVariant(variants.get(0), "log.dry", 1, 8, "gt6modern:log_dry");
        assertVariant(variants.get(1), "log.rotten", 1, 3, "gt6modern:log_rotten");
        assertVariant(variants.get(2), "log.mossy", 1, 8, "gt6modern:log_mossy");
        assertVariant(variants.get(3), "log.frozen", 1, 8, "gt6modern:log_frozen");
    }

    @Test
    void treesLockLegacyRegistrationOrderAndValues() {
        // L607-L615, in order.
        var species = OverworldTrees.SPECIES;
        assertEquals(9, species.size());
        assertSpecies(species.get(0), "tree.rubber", 1, 5, "gt6modern:rubber_log");
        assertSpecies(species.get(1), "tree.maple", 1, 5, "gt6modern:maple_log");
        assertSpecies(species.get(2), "tree.willow", 1, 4, "gt6modern:willow_log");
        assertSpecies(species.get(3), "tree.bluemahoe", 1, 3, "gt6modern:bluemahoe_log");
        assertSpecies(species.get(4), "tree.hazel", 1, 32, "gt6modern:hazel_log");
        assertSpecies(species.get(5), "tree.cinnamon", 1, 3, "gt6modern:cinnamon_log");
        assertSpecies(species.get(6), "tree.coconut", 1, 1, "gt6modern:coconut_log");
        assertSpecies(species.get(7), "tree.rainbowood", 1, 4, "gt6modern:rainbowood_log");
        assertSpecies(species.get(8), "tree.bluespruce", 1, 32, "gt6modern:bluespruce_log");
        Set<String> leaves = new HashSet<>();
        for (var entry : species) {
            assertTrue(leaves.add(entry.leavesBlock().toString()));
        }
    }

    @Test
    void plantsLockLegacyRegistrationOrderAndValues() {
        // L630 sticks(2,2); L632 glowtus(16,2); L633 bush(1,4).
        var plants = OverworldSurfacePlants.PLANTS;
        assertEquals(3, plants.size());
        assertPlant(plants.get(0), "sticks", 2, 2, "gt6modern:sticks");
        assertPlant(plants.get(1), "plant.glowtus", 16, 2, "gt6modern:glowtus");
        assertPlant(plants.get(2), "plant.bush", 1, 4, "gt6modern:bush");
    }

    @Test
    void blackSandAndTurfLockLegacyValues() {
        // WorldgenBlackSand L52/L59 and WorldgenTurf L52/L53.
        assertEquals(64, OverworldBlackSand.PROBABILITY);
        assertEquals(32, OverworldTurf.PROBABILITY);
        assertEquals(12, OverworldBlackSand.LOWER_OFFSET);
        assertEquals(12, OverworldTurf.LOWER_OFFSET);
        assertEquals("river.magnetite", OverworldBlackSand.REGISTRATION_NAME);
        assertEquals("swamp.turf", OverworldTurf.REGISTRATION_NAME);
        // BlockSands.java L34-L36: exactly three sand metas (the brief's
        // "16 variants" claim is corrected in D097).
        assertEquals(3, OverworldBlackSand.SAND_VARIANTS.size());
        assertEquals(
            "gt6modern:sand_magnetite", OverworldBlackSand.SAND_VARIANTS.get(0).toString());
        assertEquals(
            "gt6modern:peat", OverworldTurf.PEAT_BLOCK.toString());
    }

    @Test
    void totalRegistrationCountIsTwentyTwo() {
        // 3 water + 3 (pylons/blacksand/turf) + 4 logs + 9 trees + 3 plants.
        int total = OverworldSurfaceWaters.PASSES.size()
            + 3
            + OverworldGroundLogs.VARIANTS.size()
            + OverworldTrees.SPECIES.size()
            + OverworldSurfacePlants.PLANTS.size();
        assertEquals(22, total);
    }

    private static void assertVariant(
        OverworldGroundLogs.Variant variant, String name,
        int amount, int probability, String block
    ) {
        assertEquals(name, variant.registrationName());
        assertEquals(amount, variant.amount());
        assertEquals(probability, variant.probability());
        assertEquals(block, variant.blockId().toString());
    }

    private static void assertSpecies(
        OverworldTrees.Species species, String name,
        int amount, int probability, String log
    ) {
        assertEquals(name, species.registrationName());
        assertEquals(amount, species.amount());
        assertEquals(probability, species.probability());
        assertEquals(log, species.logBlock().toString());
    }

    private static void assertPlant(
        OverworldSurfacePlants.Kind kind, String name,
        int amount, int probability, String block
    ) {
        assertEquals(name, kind.registrationName());
        assertEquals(amount, kind.amount());
        assertEquals(probability, kind.probability());
        assertEquals(block, kind.blockId().toString());
    }
}
