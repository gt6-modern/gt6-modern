// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.worldgen.LimestoneStoneLayerRemainderCatalog.AddFamily;
import org.gt6modern.core.worldgen.LimestoneStoneLayerRemainderCatalog.Resolution;
import org.gt6modern.core.worldgen.LimestoneStoneLayerRemainderCatalog.Summary;
import org.junit.jupiter.api.Test;

/** Pinned-source locks for Loader_Worldgen.java L297-L336. */
class LimestoneStoneLayerRemainderCatalogTest {

    @Test
    void addRowsKeepExactLegacyOrderAndConserveTheAggregate() {
        var adds = LimestoneStoneLayerRemainderCatalog.adds();
        assertEquals(
            List.of(297, 298, 299, 303, 304, 305, 306, 307, 310, 315, 326),
            adds.stream().map(row -> row.sourceLine()).toList()
        );
        assertEquals(
            List.of(
                AddFamily.DOLOMITE_ALIAS, AddFamily.DOLOMITE_ALIAS,
                AddFamily.DOLOMITE_ALIAS, AddFamily.LIMESTONE_ALIAS,
                AddFamily.LIMESTONE_ALIAS, AddFamily.LIMESTONE_ALIAS,
                AddFamily.LIMESTONE_ALIAS, AddFamily.LIMESTONE_ALIAS,
                AddFamily.LIMESTONE_ALIAS, AddFamily.BARE_INLINE,
                AddFamily.BARE_INLINE
            ),
            adds.stream().map(row -> row.family()).toList()
        );
        assertEquals(
            new Summary(11, 6, 4, 1, 23, 22, 0, 1, 0),
            LimestoneStoneLayerRemainderCatalog.summary()
        );
        assertTrue(LimestoneStoneLayerRemainderCatalog.interfaces().isEmpty());
    }

    @Test
    void inlineRowsLockEveryLegacyTupleAndTheOnlyMaterialBlocker() {
        assertEquals(
            List.of(
                "300:bone:8:30:60:DEFERRED_MATERIAL",
                "308:salt:8:40:80:ALREADY_MIGRATED",
                "311:stibnite:24:10:30:ALREADY_MIGRATED",
                "312:galena:8:30:120:ALREADY_MIGRATED",
                "313:lead:16:50:70:ALREADY_MIGRATED",
                "316:pyrite:16:0:30:ALREADY_MIGRATED",
                "317:arsenopyrite:16:0:20:ALREADY_MIGRATED",
                "318:galena:8:5:25:ALREADY_MIGRATED",
                "319:galena:8:80:120:ALREADY_MIGRATED",
                "320:wulfenite:32:30:45:ALREADY_MIGRATED",
                "321:powellite:32:35:50:ALREADY_MIGRATED",
                "322:molybdenite:128:30:50:ALREADY_MIGRATED",
                "323:tetrahedrite:8:40:80:ALREADY_MIGRATED",
                "324:copper:16:40:80:ALREADY_MIGRATED",
                "327:scheelite:64:0:16:ALREADY_MIGRATED",
                "328:wolframite:64:0:16:ALREADY_MIGRATED",
                "329:ferberite:64:0:16:ALREADY_MIGRATED",
                "330:huebnerite:64:0:16:ALREADY_MIGRATED",
                "331:tungstate:64:0:16:ALREADY_MIGRATED",
                "332:yellow_limonite:8:16:48:ALREADY_MIGRATED",
                "333:brown_limonite:8:32:64:ALREADY_MIGRATED",
                "334:malachite:12:16:64:ALREADY_MIGRATED",
                "335:azurite:24:16:64:ALREADY_MIGRATED"
            ),
            LimestoneStoneLayerRemainderCatalog.inlineOres().stream()
                .map(row -> row.sourceLine() + ":" + row.materialPath() + ":"
                    + row.chanceDivisor() + ":" + row.legacyMinimumY() + ":"
                    + row.legacyMaximumY() + ":" + row.resolution())
                .toList()
        );
        assertEquals(
            List.of("bone"),
            LimestoneStoneLayerRemainderCatalog.inlineOres().stream()
                .filter(row -> row.resolution() == Resolution.DEFERRED_MATERIAL)
                .map(row -> row.materialPath())
                .toList()
        );
    }

    @Test
    void currentRuntimeContainsOnlyTheFourReadyFallbackAdditions() {
        List<StoneLayerDefinition> layers = OverworldStoneLayers.layers();
        List<String> layerIds = layers.stream().map(StoneLayerDefinition::layerId).toList();
        assertEquals(layerIds.size(), new HashSet<>(layerIds).size());
        assertEquals(
            List.of(
                "limestone_pfaa_medium_0", "limestone_min",
                "limestone_eb_3", "limestone_bop_rocks"
            ),
            LimestoneStoneLayerRemainderCatalog.migratedNowLayerIds()
        );
        assertEquals(
            List.of(
                "limestone_sedimentary_5", "limestone_pfaa_medium_0",
                "limestone_min", "limestone_eb_3", "limestone_bop_rocks",
                "limestone_chsl"
            ),
            layerIds.subList(
                layerIds.indexOf("limestone_sedimentary_5"),
                layerIds.indexOf("limestone_chsl") + 1
            )
        );

        for (String id : LimestoneStoneLayerRemainderCatalog.migratedNowLayerIds()) {
            StoneLayerDefinition layer = layers.stream()
                .filter(candidate -> candidate.layerId().equals(id))
                .findFirst()
                .orElseThrow();
            assertEquals("gt6modern:limestone", layer.material().toString());
            assertEquals("gt6modern:limestone", layer.stoneBlock().toString());
            assertEquals("gt6modern:deepslate_limestone", layer.deepslateBlock().toString());
            assertTrue(layer.inlineSites().isEmpty());
            assertFalse(layer.noDeep());
        }
        assertFalse(layerIds.contains("dolomite_eb_8"));
    }

    @Test
    void runtimeMaterialReadinessNowIncludesTheFormerlyDeferredBoneRows() {
        var registry = StarterMaterials.createRegistry();
        assertTrue(registry.get(MaterialId.gt6Modern("dolomite")).isPresent());
        assertTrue(registry.get(MaterialId.gt6Modern("bone")).isPresent());

        Set<String> migratedInlineMaterials = LimestoneStoneLayerRemainderCatalog.inlineOres()
            .stream()
            .filter(row -> row.resolution() == Resolution.ALREADY_MIGRATED)
            .map(row -> row.materialPath())
            .collect(java.util.stream.Collectors.toSet());
        for (String material : migratedInlineMaterials) {
            assertTrue(
                registry.get(MaterialId.gt6Modern(material)).isPresent(),
                () -> "missing runtime material " + material
            );
        }
    }
}
