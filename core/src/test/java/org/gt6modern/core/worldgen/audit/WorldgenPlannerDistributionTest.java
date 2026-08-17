// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.OreVeinDefinition;
import org.gt6modern.core.worldgen.OreVeinHeightRange;
import org.gt6modern.core.worldgen.OreVeinId;
import org.gt6modern.core.worldgen.OreVeinMaterials;
import org.gt6modern.core.worldgen.OreVeinPlacement;
import org.gt6modern.core.worldgen.OreVeinPlacementPlanner;
import org.gt6modern.core.worldgen.OreVeinRegion;
import org.gt6modern.core.worldgen.WorldgenLocation;
import org.gt6modern.core.worldgen.WorldgenPlacementScope;
import org.junit.jupiter.api.Test;

class WorldgenPlannerDistributionTest {
    private static final long SEED = 602_214_076_000L;
    private static final NamespacedId OVERWORLD = NamespacedId.parse(
        "minecraft:overworld"
    );
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");
    private static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:t102_calibration"
    );
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");
    private static final WorldgenAuditBounds BOUNDS = new WorldgenAuditBounds(
        -8,
        7,
        -8,
        7,
        -64,
        320
    );
    private static final OreVeinCatalog CATALOG = new OreVeinCatalog(List.of(
        definition("deep", new OreVeinHeightRange(-56, 0), 30),
        definition("cross_layer", new OreVeinHeightRange(-16, 48), 20)
    ));

    @Test
    void fixedSeedDistributionIsChunkOrderIndependentAndBounded() {
        WorldgenDistributionSnapshot forward = assertTimeoutPreemptively(
            Duration.ofSeconds(3),
            () -> audit(3, false)
        );
        WorldgenDistributionSnapshot reversed = assertTimeoutPreemptively(
            Duration.ofSeconds(3),
            () -> audit(3, true)
        );

        assertEquals(forward.deterministicDigest(), reversed.deterministicDigest());
        assertEquals(forward.counts(), reversed.counts());
        assertEquals(forward.veins(), reversed.veins());
        assertTrue(forward.observedOreBlocks() > 0);
        assertTrue(forward.observedOreBlocks() < 1_000_000);
        assertTrue(forward.counts().stream().anyMatch(
            count -> count.yBand().minimumY() < 0
        ));
        assertTrue(forward.counts().stream().anyMatch(
            count -> count.yBand().maximumYExclusive() > 0
        ));
        WorldgenAuditPolicy.requireValid(forward);
    }

    @Test
    void widerGridProducesFewerCalibrationVeinsWithoutChangingTheAlgorithm() {
        WorldgenDistributionSnapshot legacySpacing = audit(3, false);
        WorldgenDistributionSnapshot widerSpacing = audit(5, false);

        assertTrue(legacySpacing.veins().size() > widerSpacing.veins().size());
        assertTrue(
            legacySpacing.observedOreBlocks() > widerSpacing.observedOreBlocks()
        );
    }

    private static WorldgenDistributionSnapshot audit(
        int gridSpacingChunks,
        boolean reverseChunkOrder
    ) {
        WorldgenDistributionAccumulator accumulator =
            new WorldgenDistributionAccumulator(
                WorldgenAuditMode.GT6_REPLACEMENT,
                SEED,
                OVERWORLD,
                configurationDigest(gridSpacingChunks),
                BOUNDS,
                32
            );
        WorldgenLocation location = new WorldgenLocation(
            OVERWORLD,
            Set.of(),
            PLAINS,
            Set.of()
        );
        List<ChunkCoordinate> chunks = new ArrayList<>();
        for (int chunkX = BOUNDS.minimumChunkX(); chunkX <= BOUNDS.maximumChunkX(); chunkX++) {
            for (int chunkZ = BOUNDS.minimumChunkZ();
                 chunkZ <= BOUNDS.maximumChunkZ();
                 chunkZ++) {
                chunks.add(new ChunkCoordinate(chunkX, chunkZ));
            }
        }
        if (reverseChunkOrder) {
            Collections.reverse(chunks);
        }

        TreeMap<BlockCoordinate, NamespacedId> blocks = new TreeMap<>();
        for (ChunkCoordinate chunk : chunks) {
            for (OreVeinRegion region : OreVeinRegion.candidatesIntersectingChunk(
                chunk.x(),
                chunk.z(),
                24,
                gridSpacingChunks
            )) {
                OreVeinPlacement placement = OreVeinPlacementPlanner.plan(
                    SEED,
                    OVERWORLD,
                    CATALOG_ID,
                    region,
                    CATALOG,
                    location,
                    gridSpacingChunks,
                    0,
                    0
                ).orElseThrow();
                if (!placement.intersectsChunk(chunk.x(), chunk.z())) {
                    continue;
                }
                accumulator.recordVein(new WorldgenVeinIdentity(
                    region.x(),
                    region.z(),
                    placement.definition().id(),
                    placement.identitySeed()
                ));
                placement.forEachAttemptInChunk(
                    chunk.x(),
                    chunk.z(),
                    BOUNDS.minimumBuildY(),
                    BOUNDS.maximumBuildYExclusive(),
                    (x, y, z, material) -> blocks.put(
                        new BlockCoordinate(x, y, z),
                        blockId(material, y)
                    )
                );
            }
        }
        blocks.forEach((coordinate, blockId) -> accumulator.recordOre(
            coordinate.x(),
            coordinate.y(),
            coordinate.z(),
            blockId,
            PLAINS
        ));
        return accumulator.snapshot();
    }

    private static OreVeinDefinition definition(
        String path,
        OreVeinHeightRange height,
        int weight
    ) {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("t102_" + path),
            true,
            height,
            weight,
            4,
            24,
            0,
            false,
            OreVeinMaterials.of(
                StarterMaterials.COPPER_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.TIN_ID,
                GOLD
            ),
            WorldgenPlacementScope.dimensions(Set.of(OVERWORLD))
        );
    }

    private static NamespacedId blockId(MaterialId material, int y) {
        String prefix = y < 0 ? "deepslate_" : "";
        return new NamespacedId(
            "gt6modern",
            prefix + material.value().path() + "_ore"
        );
    }

    private static String configurationDigest(int spacing) {
        return switch (spacing) {
            case 3 -> "3".repeat(64);
            case 5 -> "5".repeat(64);
            default -> throw new IllegalArgumentException("Unexpected test spacing");
        };
    }

    private record ChunkCoordinate(int x, int z) {
    }

    private record BlockCoordinate(int x, int y, int z)
            implements Comparable<BlockCoordinate> {
        @Override
        public int compareTo(BlockCoordinate other) {
            int xOrder = Integer.compare(x, other.x);
            if (xOrder != 0) {
                return xOrder;
            }
            int yOrder = Integer.compare(y, other.y);
            return yOrder != 0 ? yOrder : Integer.compare(z, other.z);
        }
    }
}
