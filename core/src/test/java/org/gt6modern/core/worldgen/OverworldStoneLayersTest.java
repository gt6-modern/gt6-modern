// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.FluoriteMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

/**
 * T127G task 7 (D093) + task 9 (D096) + W-D3 plus the chalky remainder: the
 * 48-entry Overworld stone-layer slice locked as a two-slice concatenation with per-family legacy order
 * kept inside each slice, plus regression locks for the verbatim legacy
 * noise port (NoiseGenerator.java) and the task-9 inline ore tables.
 */
class OverworldStoneLayersTest {

    @Test
    void sliceLocksLegacyFirstAppearanceOrderAndIdentities() {
        List<StoneLayerDefinition> layers = OverworldStoneLayers.layers();
        // Task 7 first slice (8 entries, legacy first own-identity
        // appearances L231/L259/L278/L297/L342/L357/L367/L384) + task 9
        // Diorite L385 clean-install fallback share + task 9 inline-ore slice
        // (19 entries, per-family legacy order; fix-round
        // I-2 adds limestone_sedimentary_5/L299). The composite is a
        // two-slice concatenation, not the absolute legacy list order
        // (review M-1).
        assertEquals(48, layers.size());
        assertEquals(
            List.of(
                "basalt", "andesite", "marble", "limestone",
                "granite_black", "granite_black_igneous_9", "granite_red", "granite_red_min_granite", "diorite",
                "diorite_mineralogy",
                "basalt_hbm", "basalt_igneous_5", "basalt_primary",
                "andesite_pfaa_0", "andesite_igneous_3", "andesite_primary",
                "marble_ub", "marble_primary",
                "limestone_sedimentary_5",
                "limestone_pfaa_medium_0", "limestone_min",
                "limestone_eb_3", "limestone_bop_rocks",
                "limestone_chsl", "limestone_sedimentary_0",
                "limestone_primary", "limestone_tungsten",
                "granite_black_primary", "granite_red_primary",
                "granite_sulfur", "granite_kno3", "granite_lignite",
                "granite_topaz", "granite_apatite",
                "diorite_primary", "diorite_sapphire", "diorite_nickel",
                "marble_talc", "marble_rc", "marble_pr_exploration",
                "marble_bp", "marble_eb", "marble_pfaa", "basalt_projectred_exploration", "basalt_bluepower", "basalt_pfaa_strong_1", "basalt_min", "basalt_enhanced_biomes"
            ),
            layers.stream().map(StoneLayerDefinition::layerId).toList()
        );
        for (StoneLayerDefinition layer : layers) {
            String hostPath = layer.stoneBlock().path();
            assertEquals("gt6modern:deepslate_" + hostPath, layer.deepslateBlock().toString());
        }
    }

    @Test
    void graniteCorrectionRemovesTheDuplicateL367PlaceholderButKeepsSulfur() {
        List<String> ids = OverworldStoneLayers.layers().stream()
            .map(StoneLayerDefinition::layerId)
            .toList();
        assertFalse(ids.contains("granite"),
            "pinned L339-L382 contains no plain-Granite layer registration");
        assertEquals(1, ids.stream().filter("granite_sulfur"::equals).count(),
            "D118 sulfur must remain the sole owner of legacy L367");
        assertTrue(byId("granite_sulfur").noDeep());
    }

    @Test
    void inlineOreTablesLockLegacyValuesVerbatim() {
        // Spot locks with the legacy source line numbers (Loader_Worldgen.java):
        // chance divisor, remapped Y band and biome groups per site.
        StoneLayerDefinition graniteRed = byId("granite_red_primary");
        // L360 Pitchblende U32 0-18 -> [-60, -46]
        assertSite(graniteRed.inlineSites().get(0), "pitchblende", 32, -60, -46, 0);
        // L362 Tantalite U64 30-40 -> [-34, -24] (inverted HBM gate)
        assertSite(graniteRed.inlineSites().get(2), "tantalite", 64, -34, -24, 0);
        // L364 Coltan U16 20-50 -> [-44, -14]
        assertSite(graniteRed.inlineSites().get(4), "coltan", 16, -44, -14, 0);

        StoneLayerDefinition marble = byId("marble_primary");
        // L289 Cassiterite U16 20-80 -> [-44, 16]
        assertSite(marble.inlineSites().get(0), "cassiterite", 16, -44, 16, 0);
        // L290 Stannite U16 38-82 -> [-26, 18]
        assertSite(marble.inlineSites().get(1), "stannite", 16, -26, 18, 0);

        StoneLayerDefinition limestone = byId("limestone_tungsten");
        // L327 Scheelite U64 0-16 -> [-60, -48]
        assertSite(limestone.inlineSites().get(0), "scheelite", 64, -60, -48, 0);
        // L335 Azurite U24 16-64 -> [-48, 0]
        assertSite(limestone.inlineSites().get(8), "azurite", 24, -48, 0, 0);

        StoneLayerDefinition graniteBlack = byId("granite_black_primary");
        // L348 Emerald U64 24-48 MOUNTAINS -> [-40, -16]
        assertSite(
            graniteBlack.inlineSites().get(3), "emerald", 64, -40, -16, 1,
            StoneLayerBiomeGroup.MOUNTAINS
        );

        StoneLayerDefinition andesite = byId("andesite_primary");
        // L266 Au U8 33-64 MESA -> [-31, 0]
        assertSite(
            andesite.inlineSites().get(1), "gold", 8, -31, 0, 1,
            StoneLayerBiomeGroup.MESA
        );

        StoneLayerDefinition basaltHbm = byId("basalt_hbm");
        // L238 Asbestos U16 16-48 -> [-48, -16]
        assertSite(basaltHbm.inlineSites().get(0), "asbestos", 16, -48, -16, 0);
        // L239 FluoriteWhite U16 0-48 -> [-60, -16]. Keep the material
        // identity canonical: legacy's name maps to modern white_fluorite.
        StoneLayerOreSite whiteFluorite = basaltHbm.inlineSites().get(1);
        assertSite(whiteFluorite, "white_fluorite", 16, -60, -16, 0);
        assertEquals(FluoriteMaterials.WHITE.id(), whiteFluorite.material());
        assertEquals(
            FluoriteMaterials.WHITE,
            StarterMaterials.createRegistry().require(whiteFluorite.material())
        );
        // L240 S U8 0-32 -> [-60, -32]; the insertion preserves legacy order.
        assertSite(basaltHbm.inlineSites().get(2), "sulfur", 8, -60, -32, 0);

        assertSite(byId("andesite_igneous_3").inlineSites().get(0),
            "bromargyrite", 8, -60, -32, 0);
        assertSite(byId("marble_ub").inlineSites().get(1),
            "dioptase", 64, -40, -16, 1, StoneLayerBiomeGroup.MOUNTAINS);
        assertSite(byId("granite_apatite").inlineSites().get(2),
            "phosphorite", 24, -24, -8, 0);
        assertSite(byId("granite_apatite").inlineSites().get(3),
            "red_phosphorus", 24, -20, -12, 0);
        assertSite(byId("diorite_nickel").inlineSites().get(5),
            "alexandrite", 64, -40, -16, 1, StoneLayerBiomeGroup.JUNGLE);

        StoneLayerDefinition dolomite = byId("limestone_sedimentary_5");
        assertEquals("gt6modern:dolomite", dolomite.material().toString());
        assertEquals("gt6modern:limestone", dolomite.stoneBlock().toString());
        assertEquals("gt6modern:deepslate_limestone", dolomite.deepslateBlock().toString());
        assertFalse(dolomite.noDeep());

        // Every task-9 site carries generateIndicators = T (the legacy
        // 4-arg inline constructor, StoneLayerOres.java L50-52).
        for (StoneLayerDefinition layer : OverworldStoneLayers.layers()) {
            for (StoneLayerOreSite site : layer.inlineSites()) {
                assertTrue(site.generateIndicators());
            }
        }
    }

    @Test
    void migratedInlineSiteCountMatchesTheLegacySlice() {
        // Sites per migrated entry, counted from Loader_Worldgen.java:
        // basalt_hbm 3 (L239 white_fluorite activated), basalt_igneous_5 3,
        // basalt_primary 4, andesite_igneous_3 1,
        // andesite_primary 2, marble_ub 2,
        // marble_primary 6, limestone_sedimentary_5 0 (bone deferred,
        // fix-round I-2), limestone_chsl 1, limestone_sedimentary_0 3,
        // limestone_primary 9, limestone_tungsten 9,
        // granite_black_primary 10, granite_red_primary 5,
        // granite_topaz 2, granite_apatite 4, diorite_primary 0,
        // diorite_sapphire 7, diorite_nickel 6.
        assertEquals(3, byId("basalt_hbm").inlineSites().size());
        assertEquals(3, byId("basalt_igneous_5").inlineSites().size());
        assertEquals(4, byId("basalt_primary").inlineSites().size());
        assertEquals(0, byId("andesite_pfaa_0").inlineSites().size());
        assertEquals(1, byId("andesite_igneous_3").inlineSites().size());
        assertEquals(2, byId("andesite_primary").inlineSites().size());
        assertEquals(2, byId("marble_ub").inlineSites().size());
        assertEquals(6, byId("marble_primary").inlineSites().size());
        assertEquals(0, byId("limestone_sedimentary_5").inlineSites().size());
        assertEquals(1, byId("limestone_chsl").inlineSites().size());
        assertEquals(3, byId("limestone_sedimentary_0").inlineSites().size());
        assertEquals(9, byId("limestone_primary").inlineSites().size());
        assertEquals(9, byId("limestone_tungsten").inlineSites().size());
        assertEquals(10, byId("granite_black_primary").inlineSites().size());
        assertEquals(5, byId("granite_red_primary").inlineSites().size());
        assertEquals(2, byId("granite_topaz").inlineSites().size());
        assertEquals(4, byId("granite_apatite").inlineSites().size());
        assertEquals(0, byId("diorite_primary").inlineSites().size());
        assertEquals(7, byId("diorite_sapphire").inlineSites().size());
        assertEquals(6, byId("diorite_nickel").inlineSites().size());
        int total = OverworldStoneLayers.layers().stream()
            .mapToInt(layer -> layer.inlineSites().size())
            .sum();
        assertEquals(77, total);
    }

    @Test
    void everyNoiseIndexIsReachableAndBoundedForTheSlice() {
        StoneLayerNoise noise = new StoneLayerNoise(602214076000L, 0);
        int layerCount = OverworldStoneLayers.layers().size();
        Set<Integer> reached = new HashSet<>();
        for (int x = 0; x < 512; x++) {
            for (int z = 0; z < 256; z += 3) {
                for (int y = -60; y < 128; y += 5) {
                    int index = noise.index(x, y, z, layerCount);
                    assertTrue(index >= 0 && index < layerCount, () -> "index out of bounds: " + index);
                    reached.add(index);
                }
            }
        }
        assertEquals(
            java.util.stream.IntStream.range(0, layerCount)
                .boxed()
                .collect(java.util.stream.Collectors.toSet()),
            reached
        );
    }

    @Test
    void noiseIsDeterministicAcrossInstancesWithTheSameSeed() {
        // Regression lock for the verbatim CELL_3D port: two instances with
        // the same (seed, dimension) must agree bit-for-bit, and the sampled
        // values below are frozen so any accidental table edit fails here.
        StoneLayerNoise first = new StoneLayerNoise(42L, 0);
        StoneLayerNoise second = new StoneLayerNoise(42L, 0);
        for (int x = -64; x < 64; x += 7) {
            for (int y = -60; y < 120; y += 11) {
                for (int z = -64; z < 64; z += 13) {
                    int expected = first.index(x, y, z, OverworldStoneLayers.layers().size());
                    int actual = second.index(x, y, z, OverworldStoneLayers.layers().size());
                    assertEquals(
                        expected,
                        actual,
                        "drift at " + x + "," + y + "," + z
                    );
                }
            }
        }
        // Frozen spot values (seed 42, dimension 0), computed from the ported
        // table on 2026-08-23; NoiseGenerator.java L110-141 is the source.
        // Bit-parity evidence: a 200,000-point randomized diff against the
        // legacy NoiseGenerator (World constructor stubbed) reported zero
        // float-bit mismatches (task-7 report).
        assertEquals(0.77951455f, first.get(37, 11, 5), 0.0000001f);
        assertEquals(0.5f, first.get(-13, 40, 99), 0.0000001f);
        assertEquals(0.32782295f, first.get(100, 64, 100), 0.0000001f);
        assertEquals(-0.4158129f, first.get(-500, -32, 777), 0.0000001f);
    }

    @Test
    void verticalStrataEmergeFromTheSteeperYFrequency() {
        // Legacy mechanism: X/Z frequency 0.009 vs Y 0.075 - within one
        // column the selected index must change with Y (strata), while
        // neighbouring columns share long horizontal extents. Locking the
        // qualitative behaviour guards against a future frequency edit.
        StoneLayerNoise noise = new StoneLayerNoise(602214076000L, 0);
        Set<Integer> bands = new HashSet<>();
        for (int y = -60; y < 128; y++) {
            bands.add(noise.index(1024, y, 1024, 36));
        }
        Set<Integer> columnBands = Set.copyOf(bands);
        assertTrue(columnBands.size() >= 2, () -> "column shows no strata: " + columnBands);
    }

    private static StoneLayerDefinition byId(String layerId) {
        return OverworldStoneLayers.layers().stream()
            .filter(definition -> definition.layerId().equals(layerId))
            .findFirst()
            .orElseThrow();
    }

    private static void assertSite(
        StoneLayerOreSite site,
        String materialPath,
        int chanceDivisor,
        int minimumY,
        int maximumY,
        int biomeGroupCount,
        StoneLayerBiomeGroup... biomes
    ) {
        assertEquals("gt6modern:" + materialPath, site.material().toString());
        assertEquals(chanceDivisor, site.chanceDivisor());
        assertEquals(minimumY, site.minimumYInclusive());
        assertEquals(maximumY, site.maximumYInclusive());
        assertEquals(biomeGroupCount, site.biomes().size());
        for (StoneLayerBiomeGroup group : biomes) {
            assertTrue(site.biomes().contains(group));
        }
    }
}
