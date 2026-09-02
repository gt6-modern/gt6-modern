// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Locks the pinned Loader_Worldgen.java L254-L267 Andesite audit. */
class AndesiteStoneLayerRemainderCatalogTest {
    @Test
    void catalogLocksAllEightLayerAddsAndFourAndesiteAddsExactly() {
        List<AndesiteStoneLayerRemainderCatalog.LayerEntry> layers =
            AndesiteStoneLayerRemainderCatalog.layers();

        assertEquals(
            List.of(254, 255, 256, 257, 259, 260, 261, 264),
            layers.stream().map(entry -> entry.legacyLine()).toList()
        );
        assertEquals(
            List.of(
                "sl-andesite-rhyolite-min", "sl-andesite-rhyolite-ub-2",
                "sl-andesite-rhyolite-pfaa-7", "sl-andesite-rhyolite-eb-5",
                "sl-andesite-min", "sl-andesite-pfaa-0",
                "sl-andesite-ub-3", "sl-andesite-primary"
            ),
            layers.stream().map(entry -> entry.catalogId()).toList()
        );
        assertEquals(
            List.of(
                "MT.STONES.Rhyolite", "MT.STONES.Rhyolite",
                "MT.STONES.Rhyolite", "MT.STONES.Rhyolite",
                "MT.STONES.Andesite", "MT.STONES.Andesite",
                "MT.STONES.Andesite", "BlocksGT.Andesite"
            ),
            layers.stream().map(entry -> entry.legacySymbol()).toList()
        );
        assertEquals(
            "src/main/java/gregtech/loaders/b/Loader_Worldgen.java",
            AndesiteStoneLayerRemainderCatalog.LEGACY_FILE
        );
        assertEquals(
            "3703e40308c8c030763fd6297dea8b210d2a77b1",
            AndesiteStoneLayerRemainderCatalog.LEGACY_COMMIT
        );
        assertEquals(
            List.of(
                "rhyolite", "rhyolite", "rhyolite", "rhyolite",
                "andesite", "andesite", "andesite", "andesite"
            ),
            layers.stream().map(entry -> entry.semanticMaterial()).toList()
        );
        assertEquals(
            List.of(
                "MIN:rhyolite@0/minecraft:cobblestone@0/minecraft:mossy_cobblestone@0",
                "UB:igneousStone@10/UB:igneousCobblestone@2/minecraft:mossy_cobblestone@0",
                "PFAA:strongStone@7/PFAA:strongCobble@7/minecraft:mossy_cobblestone@0",
                "EB:enhancedbiomes.tile.stoneEB@5/"
                    + "EB:enhancedbiomes.tile.stoneCobbleEB@5/"
                    + "minecraft:mossy_cobblestone@0",
                "MIN:andesite@0/minecraft:cobblestone@0/minecraft:mossy_cobblestone@0",
                "PFAA:strongStone@0/PFAA:strongCobble@0/minecraft:mossy_cobblestone@0",
                "UB:igneousStone@11/UB:igneousCobblestone@3/"
                    + "minecraft:mossy_cobblestone@0",
                "BlocksGT.Andesite@0/BlocksGT.Andesite@1/BlocksGT.Andesite@2"
            ),
            layers.stream().map(AndesiteStoneLayerRemainderCatalogTest::hostSignature).toList()
        );

        assertEquals(
            4,
            layers.stream().filter(entry -> entry.semanticMaterial().equals("andesite")).count()
        );
        assertEquals(
            List.of(
                AndesiteStoneLayerRemainderCatalog.LayerResolution.DEFERRED_MATERIAL,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.DEFERRED_MATERIAL,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.DEFERRED_MATERIAL,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.DEFERRED_MATERIAL,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.MIGRATED_PREEXISTING,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.MIGRATED_THIS_BATCH,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.MIGRATED_PREEXISTING,
                AndesiteStoneLayerRemainderCatalog.LayerResolution.MIGRATED_PREEXISTING
            ),
            layers.stream().map(entry -> entry.resolution()).toList()
        );
        assertEquals(
            7,
            layers.stream().filter(entry ->
                entry.hostResolution()
                    == AndesiteStoneLayerRemainderCatalog.HostResolution.DEFERRED_OPTIONAL_MOD
            ).count()
        );
        assertEquals(
            "BlocksGT.Andesite@0",
            AndesiteStoneLayerRemainderCatalog.CLEAN_INSTALL_STONE_HOST
        );
        assertEquals(
            "BlocksGT.Andesite@1",
            AndesiteStoneLayerRemainderCatalog.CLEAN_INSTALL_COBBLE_HOST
        );
        assertEquals(
            "BlocksGT.Andesite@2",
            AndesiteStoneLayerRemainderCatalog.CLEAN_INSTALL_MOSSY_HOST
        );
        assertTrue(layers.subList(0, 7).stream().allMatch(entry ->
            entry.legacyMossyHost().equals("minecraft:mossy_cobblestone")
                && entry.legacyMossyMeta() == 0
        ));
        assertEquals(
            4,
            layers.stream().filter(entry ->
                entry.resolution()
                    == AndesiteStoneLayerRemainderCatalog.LayerResolution.DEFERRED_MATERIAL
            ).count()
        );
        assertEquals(
            List.of("", "", "", ""),
            layers.subList(0, 4).stream().map(entry -> entry.modernLayerId()).toList()
        );
        assertTrue(layers.subList(0, 4).stream().allMatch(entry ->
            entry.blocker().contains("rhyolite")
        ));
    }

    @Test
    void exactlyOneNewFallbackShareIsLinkedIntoTheProductionOrder() {
        AndesiteStoneLayerRemainderCatalog.LayerEntry migrated =
            AndesiteStoneLayerRemainderCatalog.migratedThisBatch();
        assertEquals(260, migrated.legacyLine());
        assertEquals("andesite_pfaa_0", migrated.modernLayerId());
        assertEquals("andesite", migrated.semanticMaterial());
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.HostResolution.DEFERRED_OPTIONAL_MOD,
            migrated.hostResolution()
        );

        Map<String, StoneLayerDefinition> runtime = OverworldStoneLayers.layers().stream()
            .collect(Collectors.toMap(StoneLayerDefinition::layerId, Function.identity()));
        assertEquals(48, runtime.size());
        assertEquals(
            Set.of("andesite", "andesite_pfaa_0", "andesite_igneous_3", "andesite_primary"),
            AndesiteStoneLayerRemainderCatalog.layers().stream()
                .filter(entry -> entry.semanticMaterial().equals("andesite"))
                .map(entry -> entry.modernLayerId())
                .collect(Collectors.toSet())
        );
        StoneLayerDefinition definition = runtime.get("andesite_pfaa_0");
        assertEquals("gt6modern:andesite", definition.material().toString());
        assertEquals("gt6modern:andesite", definition.stoneBlock().toString());
        assertEquals("gt6modern:deepslate_andesite", definition.deepslateBlock().toString());
        assertTrue(definition.inlineSites().isEmpty());

        List<String> ids = OverworldStoneLayers.layers().stream()
            .map(StoneLayerDefinition::layerId)
            .toList();
        assertTrue(ids.indexOf("andesite") < ids.indexOf("andesite_pfaa_0"));
        assertTrue(ids.indexOf("andesite_pfaa_0") < ids.indexOf("andesite_igneous_3"));
        assertFalse(ids.stream().anyMatch(id -> id.contains("rhyolite")));
    }

    @Test
    void bromargyriteAndBothGoldSitesStayExact() {
        List<AndesiteStoneLayerRemainderCatalog.InlineSiteEntry> sites =
            AndesiteStoneLayerRemainderCatalog.inlineSites();
        assertEquals(
            List.of(262, 265, 266),
            sites.stream().map(entry -> entry.legacyLine()).toList()
        );
        assertEquals(
            List.of("MT.OREMATS.Bromargyrite", "MT.Au", "MT.Au"),
            sites.stream().map(entry -> entry.legacySymbol()).toList()
        );
        assertEquals(
            List.of(
                "261:bromargyrite:8:0:32:",
                "264:gold:12:0:32:",
                "264:gold:8:33:64:MESA"
            ),
            sites.stream().map(AndesiteStoneLayerRemainderCatalogTest::siteSignature).toList()
        );
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.SiteResolution.MIGRATED_THIS_BATCH,
            sites.getFirst().resolution()
        );
        assertTrue(sites.getFirst().blocker().isEmpty());

        StoneLayerDefinition igneous = byId("andesite_igneous_3");
        assertEquals(1, igneous.inlineSites().size());
        assertEquals(MaterialId.gt6Modern("bromargyrite"), igneous.inlineSites().getFirst().material());
        StoneLayerDefinition primary = byId("andesite_primary");
        assertEquals(2, primary.inlineSites().size());
        assertSite(primary.inlineSites().get(0), 12, -60, -32, Set.of());
        assertSite(
            primary.inlineSites().get(1), 8, -31, 0,
            Set.of(StoneLayerBiomeGroup.MESA)
        );
    }

    @Test
    void globalAddInlineAndDirectedCountsRemainConserved() {
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.LEGACY_GLOBAL_LAYER_ADDS,
            AndesiteStoneLayerRemainderCatalog.MODERN_GLOBAL_LAYER_ADDS
                + AndesiteStoneLayerRemainderCatalog.DEFERRED_GLOBAL_LAYER_ADDS
        );
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.LEGACY_GLOBAL_INLINE_SITES,
            AndesiteStoneLayerRemainderCatalog.MODERN_GLOBAL_INLINE_SITES
                + AndesiteStoneLayerRemainderCatalog.DEFERRED_GLOBAL_INLINE_SITES
        );
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.LEGACY_GLOBAL_DIRECTED_SITES,
            AndesiteStoneLayerRemainderCatalog.MODERN_GLOBAL_DIRECTED_SITES
                + AndesiteStoneLayerRemainderCatalog.DEFERRED_GLOBAL_DIRECTED_SITES
        );
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.MODERN_GLOBAL_LAYER_ADDS,
            OverworldStoneLayers.layers().size()
        );
        assertEquals(
            AndesiteStoneLayerRemainderCatalog.MODERN_GLOBAL_INLINE_SITES,
            OverworldStoneLayers.layers().stream()
                .mapToInt(layer -> layer.inlineSites().size())
                .sum()
        );
    }

    private static String hostSignature(AndesiteStoneLayerRemainderCatalog.LayerEntry entry) {
        return entry.legacyStoneHost() + "@" + entry.legacyStoneMeta()
            + "/" + entry.legacyCobbleHost() + "@" + entry.legacyCobbleMeta()
            + "/" + entry.legacyMossyHost() + "@" + entry.legacyMossyMeta();
    }

    private static String siteSignature(
        AndesiteStoneLayerRemainderCatalog.InlineSiteEntry entry
    ) {
        return entry.parentLayerLine() + ":" + entry.material() + ":"
            + entry.chanceDivisor() + ":" + entry.legacyMinimumY() + ":"
            + entry.legacyMaximumY() + ":" + entry.biomeGroup();
    }

    private static StoneLayerDefinition byId(String layerId) {
        return OverworldStoneLayers.layers().stream()
            .filter(definition -> definition.layerId().equals(layerId))
            .findFirst()
            .orElseThrow();
    }

    private static void assertSite(
        StoneLayerOreSite site,
        int chanceDivisor,
        int minimumY,
        int maximumY,
        Set<StoneLayerBiomeGroup> biomes
    ) {
        assertEquals("gt6modern:gold", site.material().toString());
        assertEquals(chanceDivisor, site.chanceDivisor());
        assertEquals(minimumY, site.minimumYInclusive());
        assertEquals(maximumY, site.maximumYInclusive());
        assertEquals(biomes, site.biomes());
        assertTrue(site.generateIndicators());
    }
}
