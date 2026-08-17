// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreVeinPlacementPlannerTest {
    private static final NamespacedId OVERWORLD = new NamespacedId("minecraft", "overworld");
    private static final NamespacedId PLAINS = new NamespacedId("minecraft", "plains");
    private static final NamespacedId MINING_DIMENSION = new NamespacedId(
        "example",
        "mining"
    );
    private static final NamespacedId CATALOG = new NamespacedId(
        "gt6modern",
        "test_catalog"
    );
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");

    @Test
    void regionCandidatesCoverNegativeCoordinatesAndRemainStable() {
        List<OreVeinRegion> expected = List.of(
            new OreVeinRegion(-1, -1),
            new OreVeinRegion(-1, 0),
            new OreVeinRegion(0, -1),
            new OreVeinRegion(0, 0)
        );

        assertEquals(
            expected,
            OreVeinRegion.candidatesIntersectingChunk(0, 0, 24, 3)
        );
        assertEquals(-2, expected.getFirst().originChunkX(3));
        assertEquals(-32, expected.getFirst().originBlockX(3));
    }

    @Test
    void planningIsRegionStableAndPreservesSignedFourRoleLayers() {
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(definition(0)));
        WorldgenLocation location = location(OVERWORLD);
        OreVeinRegion region = new OreVeinRegion(0, 0);

        OreVeinPlacement first = OreVeinPlacementPlanner.plan(
            0x1234_5678_9abc_def0L,
            OVERWORLD,
            CATALOG,
            region,
            catalog,
            location,
            3,
            0,
            0
        ).orElseThrow();
        OreVeinPlacement repeated = OreVeinPlacementPlanner.plan(
            0x1234_5678_9abc_def0L,
            OVERWORLD,
            CATALOG,
            region,
            catalog,
            location,
            3,
            0,
            0
        ).orElseThrow();

        assertEquals(first, repeated);
        assertTrue(first.baseY() < 0, "The signed test range must select a negative base Y");

        List<Attempt> attempts = new ArrayList<>();
        int chunkX = region.originChunkX(3);
        int chunkZ = region.originChunkZ(3);
        first.forEachAttemptInChunk(
            chunkX,
            chunkZ,
            -64,
            320,
            (x, y, z, material) -> attempts.add(new Attempt(x, y, z, material))
        );

        assertFalse(attempts.isEmpty());
        assertTrue(attempts.stream().allMatch(attempt -> attempt.x >= chunkX * 16));
        assertTrue(attempts.stream().allMatch(attempt -> attempt.x <= chunkX * 16 + 15));
        assertTrue(attempts.stream().allMatch(attempt -> attempt.z >= chunkZ * 16));
        assertTrue(attempts.stream().allMatch(attempt -> attempt.z <= chunkZ * 16 + 15));
        assertEquals(
            Set.of(
                StarterMaterials.COPPER_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.TIN_ID,
                GOLD
            ),
            attempts.stream().map(Attempt::material).collect(
                java.util.stream.Collectors.toUnmodifiableSet()
            )
        );
        assertTrue(attempts.stream().anyMatch(attempt -> attempt.y == first.baseY() - 1));
        assertTrue(attempts.stream().anyMatch(attempt -> attempt.y == first.baseY() + 5));
    }

    @Test
    void oneSpawnDistanceDecisionRejectsTheWholeRegion() {
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(definition(64)));

        assertTrue(OreVeinPlacementPlanner.plan(
            99L,
            OVERWORLD,
            CATALOG,
            new OreVeinRegion(0, 0),
            catalog,
            location(OVERWORLD),
            3,
            0,
            0
        ).isEmpty());
    }

    @Test
    void dimensionAndCatalogIdentityBothSaltTheRegion() {
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(definition(0)));
        OreVeinRegion region = new OreVeinRegion(10, -7);
        OreVeinPlacement overworld = OreVeinPlacementPlanner.plan(
            42L,
            OVERWORLD,
            CATALOG,
            region,
            catalog,
            location(OVERWORLD),
            3,
            0,
            0
        ).orElseThrow();
        OreVeinPlacement mining = OreVeinPlacementPlanner.plan(
            42L,
            MINING_DIMENSION,
            CATALOG,
            region,
            catalog,
            location(MINING_DIMENSION),
            3,
            0,
            0
        ).orElseThrow();
        OreVeinPlacement anotherCatalog = OreVeinPlacementPlanner.plan(
            42L,
            OVERWORLD,
            new NamespacedId("gt6modern", "another_catalog"),
            region,
            catalog,
            location(OVERWORLD),
            3,
            0,
            0
        ).orElseThrow();

        assertFalse(overworld.identitySeed() == mining.identitySeed());
        assertFalse(overworld.identitySeed() == anotherCatalog.identitySeed());

        OreVeinPlacement widerGrid = OreVeinPlacementPlanner.plan(
            42L,
            OVERWORLD,
            CATALOG,
            region,
            catalog,
            location(OVERWORLD),
            5,
            0,
            0
        ).orElseThrow();
        assertFalse(overworld.identitySeed() == widerGrid.identitySeed());
    }

    private static OreVeinDefinition definition(int spawnDistance) {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("test_vein"),
            true,
            new OreVeinHeightRange(-32, 0),
            10,
            100,
            24,
            spawnDistance,
            true,
            OreVeinMaterials.of(
                StarterMaterials.COPPER_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.TIN_ID,
                GOLD
            ),
            WorldgenPlacementScope.dimensions(Set.of(OVERWORLD, MINING_DIMENSION))
        );
    }

    private static WorldgenLocation location(NamespacedId dimension) {
        return new WorldgenLocation(dimension, Set.of(), PLAINS, Set.of());
    }

    private record Attempt(int x, int y, int z, MaterialId material) {
    }
}
