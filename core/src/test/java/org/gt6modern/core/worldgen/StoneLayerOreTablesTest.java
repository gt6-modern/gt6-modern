// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/**
 * T127G task 8 (D094): assignment-table locks for the migrated
 * {@code StoneLayerOres} slice — counts, order, exact chances and bands,
 * with the legacy source lines in comments so transcription drift fails
 * here (CONVENTIONS §5 mirror-the-source testing).
 */
class StoneLayerOreTablesTest {

    @Test
    void deepslateTableLocksCountAndOrder() {
        // Loader_Worldgen.java L62-L97: 36 unconditional sites (the 42-site
        // block has 6 mod-gated null slots at L98-L103 that are absent in a
        // clean install, exactly as here).
        assertEquals(36, StoneLayerOreTables.DEEPSLATE_SITES.size());
        assertEquals(
            "emerald",
            StoneLayerOreTables.DEEPSLATE_SITES.get(0).material().value().path()
        );
        assertEquals(
            "coal",
            StoneLayerOreTables.DEEPSLATE_SITES
                .get(StoneLayerOreTables.DEEPSLATE_SITES.size() - 1)
                .material().value().path()
        );
        // L63 diamond is the second entry, before lapis (L64).
        assertEquals(
            "diamond",
            StoneLayerOreTables.DEEPSLATE_SITES.get(1).material().value().path()
        );
    }

    @Test
    void deepslateTableSpotChecksExactValues() {
        // L62: Emerald, F, U64, 0, 32, BIOMES_MOUNTAINS — D092 remap
        // (0,32) -> (-60,-32); U64 = 648648000/64 = 10135125.
        StoneLayerOreSite emerald = StoneLayerOreTables.DEEPSLATE_SITES.get(0);
        assertEquals(MaterialId.gt6Modern("emerald"), emerald.material());
        assertEquals(64, emerald.chanceDivisor());
        assertEquals(10_135_125L, StoneLayerOreSite.chanceOf(64));
        assertEquals(-60, emerald.minimumYInclusive());
        assertEquals(-32, emerald.maximumYInclusive());
        assertEquals(Set.of(StoneLayerBiomeGroup.MOUNTAINS), emerald.biomes());
        assertFalse(emerald.generateIndicators(), "L62 passes aGenerateIndicators = F");

        // L64: Lapis, U12, 16, 24, (FROZEN, TAIGA) — U12 = 54054000,
        // remap (16,24) -> (-48,-40).
        StoneLayerOreSite lapis = StoneLayerOreTables.DEEPSLATE_SITES.get(2);
        assertEquals(54_054_000L, StoneLayerOreSite.chanceOf(lapis.chanceDivisor()));
        assertEquals(-48, lapis.minimumYInclusive());
        assertEquals(-40, lapis.maximumYInclusive());
        assertEquals(
            Set.of(StoneLayerBiomeGroup.FROZEN, StoneLayerBiomeGroup.TAIGA),
            lapis.biomes()
        );

        // L75: Redstone, U16, 0, 20 — the only biome-agnostic deepslate site.
        StoneLayerOreSite redstone = StoneLayerOreTables.DEEPSLATE_SITES.stream()
            .filter(site -> site.material().value().path().equals("redstone"))
            .findFirst().orElseThrow();
        assertTrue(redstone.isBiomeAgnostic());
        assertEquals(-60, redstone.minimumYInclusive());
        assertEquals(-44, redstone.maximumYInclusive());

        // L80: Th, U64, 10, 20 — remap (10,20) -> (-54,-44), both bounds
        // unclamped.
        StoneLayerOreSite thorium = StoneLayerOreTables.DEEPSLATE_SITES.stream()
            .filter(site -> site.material().value().path().equals("thorium"))
            .findFirst().orElseThrow();
        assertEquals(-54, thorium.minimumYInclusive());
        assertEquals(-44, thorium.maximumYInclusive());
    }

    @Test
    void chanceDerivationMatchesLegacyConstantTable() {
        // CS.java L120: U = 648648000 and the U/n constants are integer
        // division of that value.
        assertEquals(648_648_000L, StoneLayerOreSite.CHANCE_DENOMINATOR);
        assertEquals(81_081_000L, StoneLayerOreSite.chanceOf(8));   // U8
        assertEquals(40_540_500L, StoneLayerOreSite.chanceOf(16));  // U16
        assertEquals(20_270_250L, StoneLayerOreSite.chanceOf(32));  // U32
        assertEquals(2_702_700L, StoneLayerOreSite.chanceOf(240));  // U240 (table check)
        // U128 floors (648648000/128 = 5067562.5): the legacy constant is
        // the floor, and the bind(1, U, ...) lower bound never bites for
        // the divisors used by this table.
        assertEquals(5_067_562L, StoneLayerOreSite.chanceOf(128));
    }

    @Test
    void interfaceEntriesLockTheReachablePairs() {
        // The 11 migrated site lines (L502-505 x2 directions, L555-560 x2,
        // L561-565 single direction, L566-568 x2, L569-571 x2) over 9
        // directed entries.
        assertEquals(9, StoneLayerOreTables.INTERFACE_ENTRIES.size());
        List<String> pairs = StoneLayerOreTables.INTERFACE_ENTRIES.stream()
            .map(entry -> entry.topMaterial().value().path()
                + "->" + entry.bottomMaterial().value().path())
            .toList();
        assertEquals(
            List.of(
                "limestone->basalt", "basalt->limestone",
                "granite_black->marble", "marble->granite_black",
                "granite_black->basalt",
                "granite_black->granite", "granite->granite_black",
                "granite_black->granite_red", "granite_red->granite_black"
            ),
            pairs
        );
        // topbottom (not bothsides): basalt->granite_black must NOT exist.
        assertTrue(StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("basalt"), MaterialId.gt6Modern("granite_black")
        ).isEmpty());
        // bothsides: both limestone<->basalt directions carry both sites.
        assertEquals(2, StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("limestone"), MaterialId.gt6Modern("basalt")).size());
        assertEquals(2, StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("basalt"), MaterialId.gt6Modern("limestone")).size());
        assertEquals(3, StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("granite_black"), MaterialId.gt6Modern("basalt")).size());
        assertEquals(4, StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("granite_black"), MaterialId.gt6Modern("marble")).size());
    }

    @Test
    void interfaceSitesSpotCheckExactValues() {
        // L502-505 bothsides(Limestone, Basalt): Ilmenite U8 0-32 first,
        // then TiO2 (rutile) U12 0-32. Interface constructors default
        // aGenerateIndicators = T (StoneLayerOres.java L50-52).
        List<StoneLayerOreSite> sites = StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("limestone"), MaterialId.gt6Modern("basalt"));
        assertEquals("ilmenite", sites.get(0).material().value().path());
        assertEquals(81_081_000L, StoneLayerOreSite.chanceOf(sites.get(0).chanceDivisor()));
        assertEquals("rutile", sites.get(1).material().value().path());
        assertEquals(-60, sites.get(0).minimumYInclusive());
        assertEquals(-32, sites.get(0).maximumYInclusive());
        assertTrue(sites.get(0).generateIndicators());

        // L562-564 topbottom(GraniteBlack, Basalt): Diamond U64 0-32,
        // DiamondPink U32 0-32 JUNGLE, Graphite U8 0-32 — order matters
        // (first match wins at placement).
        List<StoneLayerOreSite> diamondPair = StoneLayerOreTables.interfaceSites(
            MaterialId.gt6Modern("granite_black"), MaterialId.gt6Modern("basalt"));
        assertEquals("diamond", diamondPair.get(0).material().value().path());
        assertEquals("pink_diamond", diamondPair.get(1).material().value().path());
        assertEquals(
            Set.of(StoneLayerBiomeGroup.JUNGLE),
            diamondPair.get(1).biomes()
        );
        assertEquals("graphite", diamondPair.get(2).material().value().path());
    }

    @Test
    void everyMigratedSiteReferencesARegisteredMaterialIdShape() {
        // Identity sanity only (registration itself is locked by the
        // material-catalog count test): all sites use the gt6modern
        // namespace with non-blank paths.
        for (StoneLayerOreSite site : StoneLayerOreTables.DEEPSLATE_SITES) {
            assertEquals("gt6modern", site.material().value().namespace());
            assertFalse(site.material().value().path().isBlank());
            assertTrue(site.minimumYInclusive() >= -60);
            assertTrue(site.maximumYInclusive() <= 186);
        }
    }

    @Test
    void bandEdgesFollowLegacyInclusiveSemantics() {
        // StoneLayerOres.java L82/L87: bands are inclusive on both ends;
        // remap keeps that (the -60 clamp is the D092 bottom bound).
        StoneLayerOreSite emerald = StoneLayerOreTables.DEEPSLATE_SITES.get(0);
        assertTrue(emerald.bandContains(-60));
        assertTrue(emerald.bandContains(-32));
        assertFalse(emerald.bandContains(-61));
        assertFalse(emerald.bandContains(-31));
        // Legacy set() band-edge rule (StoneLayerOres.java L100).
        assertTrue(emerald.isBandEdge(-60));
        assertTrue(emerald.isBandEdge(-32));
        assertFalse(emerald.isBandEdge(-46));
    }
}
